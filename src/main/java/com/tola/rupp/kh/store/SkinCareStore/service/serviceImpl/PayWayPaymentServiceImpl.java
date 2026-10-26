package com.tola.rupp.kh.store.SkinCareStore.service.serviceImpl;

import com.tola.rupp.kh.store.SkinCareStore.Repository.OrderRepository;
import com.tola.rupp.kh.store.SkinCareStore.Repository.PayMentMethodRepository;
import com.tola.rupp.kh.store.SkinCareStore.Repository.PaymentRepository;
import com.tola.rupp.kh.store.SkinCareStore.Repository.OrderItemDetailRepository;
import com.tola.rupp.kh.store.SkinCareStore.service.BarCodeService;
import com.tola.rupp.kh.store.SkinCareStore.service.AddToCartService;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Order;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Payment;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.PaymentMethod;
import com.tola.rupp.kh.store.SkinCareStore.audit.annotation.Auditable;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.AuditActions;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.PaymentStatus;
import com.tola.rupp.kh.store.SkinCareStore.config.PayWayClient;
import com.tola.rupp.kh.store.SkinCareStore.config.property.AbaPaywayProperties;
import com.tola.rupp.kh.store.SkinCareStore.dto.request.PayWayCallbackRequest;
import com.tola.rupp.kh.store.SkinCareStore.dto.request.PayWayPurchaseRequest;
import com.tola.rupp.kh.store.SkinCareStore.dto.response.PayWayCheckTransactionResponse;
import com.tola.rupp.kh.store.SkinCareStore.dto.response.PayWayPurchaseResponse;
import com.tola.rupp.kh.store.SkinCareStore.dto.response.PayWayQrPurchaseResponse;
import com.tola.rupp.kh.store.SkinCareStore.service.PayWayPaymentService;
import com.tola.rupp.kh.store.SkinCareStore.util.GenerateCodeNumber;
import com.tola.rupp.kh.store.SkinCareStore.util.PayWayHashUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PayWayPaymentServiceImpl implements PayWayPaymentService {

    private final PayWayClient payWayClient;
    private final AbaPaywayProperties properties;
    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final PayMentMethodRepository payMentMethodRepository;
    private final GenerateCodeNumber generateCodeNumber;
    private final OrderItemDetailRepository orderItemDetailRepository;
    private final BarCodeService barCodeService;
    private final AddToCartService addToCartService;

    private static final DateTimeFormatter UTC_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss").withZone(ZoneOffset.UTC);

    @Override
    @Transactional
    @Auditable(actions = AuditActions.CREATE, module = "PAYMENT", description = "Initiated PayWay Purchase")
    public PayWayPurchaseResponse createPurchase(PayWayPurchaseRequest request) {

        Order order = orderRepository.findById(request.orderId())
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + request.orderId()));

        // Fix #1: reuse an existing non-paid Payment row for this order instead of
        // always inserting a new one (Payment.order is a unique @OneToOne column).
        Payment existing = paymentRepository.findByOrder_Id(request.orderId()).orElse(null);
        if (existing != null && existing.getStatus() == PaymentStatus.PAID) {
            throw new IllegalStateException("Order has already been paid: " + order.getId());
        }

        BigDecimal amount = (order.getTotalAmount() != null) ? order.getTotalAmount() : request.amount();
        String amountStr = amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
        String currency = request.currency().toUpperCase();

        String tranId = generateCodeNumber.generateCodeGetWay();
        String reqTime = UTC_FORMATTER.format(Instant.now());

        String returnUrlEncoded = encodeBase64(properties.returnUrl());
        String customFieldsEncoded = encodeBase64("{\"order_id\":\"" + request.orderId() + "\"}");

        String firstname = Objects.toString(request.firstName(), "");
        String lastname = Objects.toString(request.lastName(), "");
        String email = Objects.toString(request.email(), "");
        String phone = Objects.toString(request.phone(), "");
        String cancelUrl = Objects.toString(properties.cancelUrl(), "");
        String continueSuccessUrl = Objects.toString(properties.continueSuccessUrl(), "");
        String type = "purchase";
        String paymentOption = "abapay_khqr";

        String items = "";
        String shipping = "";
        String returnDeeplink = "";
        String returnParams = "";
        String payout = "";
        String lifetime = "30";
        String additionalParams = "";
        String googlePayToken = "";
        String skipSuccessPage = "0";

        String hashData = buildPurchaseHashData(
                reqTime, properties.merchantId(), tranId, amountStr, items, shipping,
                firstname, lastname, email, phone, type, paymentOption,
                returnUrlEncoded, cancelUrl, continueSuccessUrl, returnDeeplink,
                currency, customFieldsEncoded, returnParams, payout, lifetime,
                additionalParams, googlePayToken, skipSuccessPage
        );

        String hash = PayWayHashUtil.hmacSha512(hashData, properties.apiKey());

        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("req_time", reqTime);
        form.add("merchant_id", properties.merchantId());
        form.add("tran_id", tranId);
        form.add("amount", amountStr);
        form.add("currency", currency);
        form.add("type", type);
        form.add("payment_option", paymentOption);
        form.add("firstname", firstname);
        form.add("lastname", lastname);
        form.add("email", email);
        form.add("phone", phone);
        form.add("return_url", returnUrlEncoded);
        form.add("cancel_url", cancelUrl);
        form.add("continue_success_url", continueSuccessUrl);
        form.add("custom_fields", customFieldsEncoded);
        form.add("lifetime", lifetime);
        form.add("skip_success_page", skipSuccessPage);
        form.add("hash", hash);

        String checkoutHtml = payWayClient.purchase(form);

        // Fix #1 continued: update existing row if present, otherwise create one.
        Payment payment = (existing != null) ? existing : new Payment();
        payment.setOrder(order);
        payment.setGatewayTransactionId(tranId);
        payment.setAmount(amount);
        payment.setCurrency(currency);
        payment.setStatus(PaymentStatus.PENDING);
        paymentRepository.save(payment);

        return new PayWayPurchaseResponse(request.orderId(), tranId, checkoutHtml);
    }

    private String buildPurchaseHashData(
            String reqTime, String merchantId, String tranId, String amount, String items,
            String shipping, String firstname, String lastname, String email, String phone,
            String type, String paymentOption, String returnUrl, String cancelUrl,
            String continueSuccessUrl, String returnDeeplink, String currency, String customFields,
            String returnParams, String payout, String lifetime, String additionalParams,
            String googlePayToken, String skipSuccessPage
    ) {
        return reqTime + merchantId + tranId + amount + items + shipping + firstname + lastname
                + email + phone + type + paymentOption + returnUrl + cancelUrl + continueSuccessUrl
                + returnDeeplink + currency + customFields + returnParams + payout + lifetime
                + additionalParams + googlePayToken + skipSuccessPage;
    }

    private String encodeBase64(String value) {
        if (value == null || value.isBlank()) return "";
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    @Transactional
    @Override
    public void handleCallback(PayWayCallbackRequest request, Map<String, Object> rawBody, String signature) {
        // TEMP - bypassed for local Postman testing, re-enable before deploying to production

        Payment payment = paymentRepository
                .findByGatewayTransactionId(request.tranId())
                .orElseThrow(() -> new IllegalArgumentException("Payment not found for tran_id: " + request.tranId()));

        if (payment.getStatus() == PaymentStatus.PAID) {
            return;
        }

        if (!"0".equals(request.status())) {
            payment.setStatus(PaymentStatus.FAILED);
            paymentRepository.save(payment);
            return;
        }

        if (!payment.getCurrency().equalsIgnoreCase(request.paymentCurrency())) {
            payment.setStatus(PaymentStatus.FAILED);
            paymentRepository.save(payment);
            return;
        }

        PayWayCheckTransactionResponse checkResponse = checkTransaction(request.tranId());
        if (checkResponse.data() == null) {
            throw new IllegalStateException("PayWay check transaction returned no data");
        }

        if (!Integer.valueOf(0).equals(checkResponse.data().paymentStatusCode())) {
            payment.setStatus(PaymentStatus.FAILED);
            paymentRepository.save(payment);
            return;
        }

        if (!"APPROVED".equalsIgnoreCase(checkResponse.data().paymentStatus())) {
            payment.setStatus(PaymentStatus.PROCESSING);
            paymentRepository.save(payment);
            return;
        }

        if (!payment.getCurrency().equalsIgnoreCase(checkResponse.data().paymentCurrency())) {
            payment.setStatus(PaymentStatus.FAILED);
            paymentRepository.save(payment);
            return;
        }

        payment.setStatus(PaymentStatus.PAID);
        payment.setTransactionReference(request.bankRef());
        payment.setPaidAt(LocalDateTime.now());
        paymentRepository.save(payment);

        // Clear the buyer's cart so paid items no longer show in GET /addToCart/{userId}
        addToCartService.clearActiveCartItems(payment.getOrder().getUser());

        // Mark barcodes as sold for each ordered product
        orderItemDetailRepository.findByIdOrderId(payment.getOrder().getId())
                .forEach(item -> barCodeService.markBarcodesSold(
                        item.getProduct().getId(),
                        item.getQuantity()
                ));
    }
    @Override
    public PayWayCheckTransactionResponse checkTransaction(String tranId) {
        String reqTime = UTC_FORMATTER.format(Instant.now());
        String hashData = reqTime + properties.merchantId() + tranId;
        String hash = PayWayHashUtil.hmacSha512(hashData, properties.apiKey());

        return payWayClient.checkTransaction(reqTime, properties.merchantId(), tranId, hash);
    }

    @Override
    @Transactional
    @Auditable(actions = AuditActions.UPDATE, module = "PAYMENT", description = "Cancelled PayWay Payment")
    public void cancelPayment(UUID orderId) {
        Payment payment = paymentRepository
                .findByOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found for order: " + orderId));
        payment.setStatus(PaymentStatus.CANCELLED);
        paymentRepository.save(payment);
    }

    @Override
    @Transactional
    @Auditable(actions = AuditActions.CREATE, module = "PAYMENT", description = "Initiated PayWay QR Purchase")
    public PayWayQrPurchaseResponse createQrPurchase(PayWayPurchaseRequest request) {

        Order order = orderRepository.findById(request.orderId())
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + request.orderId()));

        Payment existing = paymentRepository.findByOrder_Id(request.orderId()).orElse(null);
        if (existing != null && existing.getStatus() == PaymentStatus.PAID) {
            throw new IllegalStateException("Order has already been paid: " + order.getId());
        }

        UUID paymentMethodId;
        try {
            paymentMethodId = UUID.fromString(request.paymentMethodId());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid payment method id: " + request.paymentMethodId());
        }
        PaymentMethod paymentMethod = payMentMethodRepository
                .findById(paymentMethodId)
                .orElseThrow(() -> new IllegalArgumentException("Payment method not found: " + paymentMethodId));

        BigDecimal amount = (order.getTotalAmount() != null) ? order.getTotalAmount() : request.amount();
        String amountStr = amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
        String currency = request.currency().toUpperCase();

//        String tranId = generateTransactionId();
        String tranId = generateCodeNumber.generateCodeGetWay();
        String reqTime = UTC_FORMATTER.format(Instant.now());
        String paymentOption = "abapay_khqr_deeplink";

        String returnUrlEncoded = encodeBase64(properties.returnUrl());
        String customFieldsEncoded = encodeBase64("{\"order_id\":\"" + request.orderId() + "\"}");

        String firstname = Objects.toString(request.firstName(), "");
        String lastname = Objects.toString(request.lastName(), "");
        String email = Objects.toString(request.email(), "");
        String phone = Objects.toString(request.phone(), "");
        String cancelUrl = Objects.toString(properties.cancelUrl(), "");
        String continueSuccessUrl = Objects.toString(properties.continueSuccessUrl(), "");
        String type = "purchase";

        String items = "";
        String shipping = "";
        String returnDeeplink = "";
        String returnParams = "";
        String payout = "";
        String lifetime = "15";
        String additionalParams = "";
        String googlePayToken = "";
        String skipSuccessPage = "0";

        String hashData = buildPurchaseHashData(
                reqTime, properties.merchantId(), tranId, amountStr, items, shipping,
                firstname, lastname, email, phone, type, paymentOption,
                returnUrlEncoded, cancelUrl, continueSuccessUrl, returnDeeplink,
                currency, customFieldsEncoded, returnParams, payout, lifetime,
                additionalParams, googlePayToken, skipSuccessPage
        );

        String hash = PayWayHashUtil.hmacSha512(hashData, properties.apiKey());

        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("req_time", reqTime);
        form.add("merchant_id", properties.merchantId());
        form.add("tran_id", tranId);
        form.add("amount", amountStr);
        form.add("currency", currency);
        form.add("type", type);
        form.add("payment_option", paymentOption);
        form.add("firstname", firstname);
        form.add("lastname", lastname);
        form.add("email", email);
        form.add("phone", phone);
        form.add("return_url", returnUrlEncoded);
        form.add("cancel_url", cancelUrl);
        form.add("continue_success_url", continueSuccessUrl);
        form.add("custom_fields", customFieldsEncoded);
        form.add("lifetime", lifetime);
        form.add("skip_success_page", skipSuccessPage);
        form.add("hash", hash);

        PayWayQrPurchaseResponse rawResponse;
        try {
            rawResponse = payWayClient.purchaseQr(form);
        } catch (Exception e) {
            // If this throws, execution never reaches save() at all —
            // check your logs for this exact line to confirm.
            throw new RuntimeException("PayWay purchaseQr call failed: " + e.getMessage(), e);
        }

        String qrString = rawResponse.qrString() != null
                ? rawResponse.qrString()
                : PayWayHashUtil.extractQrPayloadFromDeeplink(rawResponse.abapayDeeplink());

        Payment payment = (existing != null) ? existing : new Payment();
        payment.setOrder(order);
        payment.setGatewayTransactionId(tranId);
        payment.setAmount(amount);
        payment.setPaymentMethod(paymentMethod);
        payment.setCurrency(currency);
        payment.setStatus(PaymentStatus.PENDING);
        payment.setBakongMd5(qrString);
        payment.setIsActive(true);
        payment.setPaidAt(LocalDateTime.now());

        // saveAndFlush forces Hibernate to send the INSERT/UPDATE immediately
        // instead of batching it until end-of-transaction — if this line throws
        // a DataIntegrityViolationException, you'll see it here instead of a
        // silent rollback later.
        paymentRepository.saveAndFlush(payment);

        return new PayWayQrPurchaseResponse(
                request.orderId(),
                tranId,
                qrString,
                rawResponse.abapayDeeplink(),
                rawResponse.checkoutQrUrl(),
                rawResponse.status()
        );
    }
}