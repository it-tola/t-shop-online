package com.it_tola.tola_store.service.serviceImpl;

import com.it_tola.tola_store.Repository.*;
import com.it_tola.tola_store.common.entity.*;
import com.it_tola.tola_store.audit.annotation.Auditable;
import com.it_tola.tola_store.common.enums.AuditActions;
import com.it_tola.tola_store.common.enums.PaymentMethod;
import com.it_tola.tola_store.common.enums.PaymentStatus;
import com.it_tola.tola_store.config.BaKongConfig;
import com.it_tola.tola_store.dto.BaKongDto;
import com.it_tola.tola_store.infrastructure.BaKongInfrastructure;
import com.it_tola.tola_store.service.AddToCartService;
import com.it_tola.tola_store.service.BaKongService;
import com.it_tola.tola_store.service.BarCodeService;
import com.it_tola.tola_store.util.GenerateCodeNumber;
import kh.gov.nbc.bakong_khqr.BakongKHQR;
import kh.gov.nbc.bakong_khqr.model.IndividualInfo;
import kh.gov.nbc.bakong_khqr.model.KHQRCurrency;
import kh.gov.nbc.bakong_khqr.model.KHQRData;
import kh.gov.nbc.bakong_khqr.model.KHQRResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.client.RestTemplate;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class BaKongServiceImpl extends BaKongConfig implements BaKongService {

    private final RestTemplate restTemplate = new RestTemplate();
    private final BaKongConfig config;
    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final GenerateCodeNumber generateCodeNumber;
    private final OrderItemDetailRepository orderItemDetailRepository;
    private final AddToCartService addToCartService;
    private final BarCodeService barCodeService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Serializable> generateQrCode(BaKongDto dto) {
        try {
            IndividualInfo info = builderIndividualInfo(dto);
            KHQRResponse<KHQRData> response = BakongKHQR.generateIndividual(info);
            if (response.getKHQRStatus() == null || response.getKHQRStatus().getCode() != 0) {
                return Map.of("error", response.getKHQRStatus() != null
                        ? response.getKHQRStatus().getMessage()
                        : "QR generation failed");
            }

            Order order = orderRepository.findById(dto.orderId())
                    .orElseThrow(() -> new RuntimeException("Order not found"));
            PaymentMethod method = PaymentMethod.fromString(dto.payMethod());
            if (method == null) {
                method = PaymentMethod.BAKONG;
            }

            Payment payment = paymentRepository.findByOrder(order).orElse(null);

            if (payment != null && payment.getStatus() == PaymentStatus.PAID) {
                return Map.of("error", "Order is already paid");
            }

            if (payment == null) {
                // First attempt: reserve stock once
                for (OrderItemDetail item : orderItemDetailRepository.findByIdOrderId(dto.orderId())) {
                    Product product = item.getProduct();
                    if (product.getAvailableStock() < item.getQuantity()) {
                        throw new RuntimeException("Product not enough stock");
                    }
                    product.setAvailableStock(product.getAvailableStock() - item.getQuantity());
                    productRepository.save(product);
                }

                payment = new Payment();
                payment.setOrder(order);
                payment.setIsActive(true);
                payment.setCreatedAt(LocalDate.now());
                payment.setGatewayTransactionId(generateCodeNumber.generateCodeGetWay());
            }

            // New or retry: refresh the fields that change per QR
            payment.setPaymentMethod(method);
            payment.setAmount(dto.amount());
            payment.setTransactionReference(dto.transactionId());
            payment.setBakongMd5(response.getData().getMd5());
            payment.setCurrency(dto.currency() != null ? dto.currency() : "USD");
            payment.setStatus(PaymentStatus.PENDING);
            payment.setUpdatedAt(LocalDate.now());
            paymentRepository.save(payment);

            return Map.of(
                    "qr", response.getData().getQr(),
                    "md5", response.getData().getMd5(),
                    "amount", dto.amount(),
                    "transactionId", dto.transactionId(),
                    "paymentMethod", method.name()
            );
        } catch (Exception e) {
            // Swallowing the exception would let the transaction commit partial work
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return Map.of("error", e.getMessage());
        }
    }

    @Override
    @Auditable(actions = AuditActions.UPDATE, module = "PAYMENT", description = "Verified Bakong Payment")
    public Map<String, Object> checkPayment(String md5) {
        try {
            if (md5 == null || md5.isBlank()) {
                return Map.of("error", "md5 is required");
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(config.getAccessToken());
            Map<String, Object> body = Map.of("md5", md5);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            ResponseEntity<Map<String, Object>> response =
                    restTemplate.exchange(
                            BaKongInfrastructure.CHECK_PAYMENT_URL,
                            HttpMethod.POST,
                            request,
                            new ParameterizedTypeReference<>() {}
                    );
            Map<String, Object> result = response.getBody();
            Payment payment = paymentRepository.findByBakongMd5(md5)
                    .orElseThrow(() -> new RuntimeException("Payment not found"));
            boolean success = result != null
                    && "0".equals(String.valueOf(result.get("responseCode")))
                    && result.get("data") != null;
            if (success) {
                // Only perform order completion once. The frontend may poll this endpoint.
                if (payment.getStatus() != PaymentStatus.PAID) {
                    payment.setStatus(PaymentStatus.PAID);
                    payment.setPaidAt(LocalDateTime.now());
                    paymentRepository.save(payment);
                    User user = payment.getOrder().getUser();
                    addToCartService.clearActiveCartItems(user);

                    // Mark barcodes as sold for each ordered product
                    Order order = payment.getOrder();
                    orderItemDetailRepository.findByIdOrderId(order.getId())
                            .forEach(item -> barCodeService.markBarcodesSold(
                                    item.getProduct().getId(),
                                    item.getQuantity()
                            ));
                }
            }
            return result != null ? result : Map.of("error", "Empty response from Bakong");
        } catch (Exception e) {
            return Map.of("error", e.getMessage());
        }
    }

    @Override
    public IndividualInfo builderIndividualInfo(BaKongDto dto) {

        IndividualInfo info = new IndividualInfo();

        info.setBakongAccountId(getBankAccountId());
        info.setCurrency(
                "USD".equalsIgnoreCase(dto.currency())
                        ? KHQRCurrency.USD
                        : KHQRCurrency.KHR
        );
        info.setMerchantName(getMerchantName());
        info.setMerchantCity(getMerchantCity());
        info.setMobileNumber(getMobileNumber());
        info.setBillNumber(dto.transactionId());

        BigDecimal amount = dto.amount()
                .setScale(2, RoundingMode.HALF_UP);

        info.setAmount(amount.doubleValue());
        info.setMerchantAlternateLanguagePreference("KM");
        info.setMerchantNameAlternateLanguage(getMerchantName());

        info.setBillNumber(dto.transactionId());
        info.setPurposeOfTransaction("Purchase Product");
        info.setStoreLabel("SkinCare Store");
        info.setTerminalLabel("POS-001");
        info.setExpirationTimestamp(
                System.currentTimeMillis() + (5 * 60 * 1000) // 5 minutes
        );

        return info;
    }
}
