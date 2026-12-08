package com.tola.rupp.kh.store.SkinCareStore.service.serviceImpl;

import com.tola.rupp.kh.store.SkinCareStore.Repository.OrderItemDetailRepository;
import com.tola.rupp.kh.store.SkinCareStore.Repository.OrderRepository;
import com.tola.rupp.kh.store.SkinCareStore.Repository.PaymentRepository;
import com.tola.rupp.kh.store.SkinCareStore.Repository.ProductRepository;
import com.tola.rupp.kh.store.SkinCareStore.audit.annotation.Auditable;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Order;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Payment;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Product;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.AuditActions;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.OrderStatus;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.PaymentMethod;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.PaymentStatus;
import com.tola.rupp.kh.store.SkinCareStore.config.PayWayClient;
import com.tola.rupp.kh.store.SkinCareStore.config.property.AbaPaywayProperties;
import com.tola.rupp.kh.store.SkinCareStore.dto.request.PayWayCallbackRequest;
import com.tola.rupp.kh.store.SkinCareStore.dto.request.PayWayPurchaseRequest;
import com.tola.rupp.kh.store.SkinCareStore.dto.response.PayWayCheckPaymentResponse;
import com.tola.rupp.kh.store.SkinCareStore.dto.response.PayWayCheckTransactionResponse;
import com.tola.rupp.kh.store.SkinCareStore.dto.response.PayWayPurchaseResponse;
import com.tola.rupp.kh.store.SkinCareStore.dto.response.PayWayQrPurchaseResponse;
import com.tola.rupp.kh.store.SkinCareStore.exception.ResourceNotFoundException;
import com.tola.rupp.kh.store.SkinCareStore.service.AddToCartService;
import com.tola.rupp.kh.store.SkinCareStore.service.BarCodeService;
import com.tola.rupp.kh.store.SkinCareStore.service.PayWayPaymentService;
import com.tola.rupp.kh.store.SkinCareStore.util.GenerateCodeNumber;
import com.tola.rupp.kh.store.SkinCareStore.util.PayWayHashUtil;
import jakarta.transaction.Transactional;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PayWayPaymentServiceImpl implements PayWayPaymentService {

    private static final DateTimeFormatter UTC_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss").withZone(ZoneOffset.UTC);

    private static final String PURCHASE_TYPE = "purchase";
    private static final String EMPTY = "";

    // Checkout (card / khqr page)
    private static final String OPTION_KHQR = "abapay_khqr";
    private static final String LIFETIME_KHQR = "30";

    // QR / deeplink (generate-qr API)
    private static final int LIFETIME_QR_MINUTES = 15;
    private static final String QR_IMAGE_TEMPLATE = "template3_color";

    private final PayWayClient payWayClient;
    private final AbaPaywayProperties properties;
    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final GenerateCodeNumber generateCodeNumber;
    private final OrderItemDetailRepository orderItemDetailRepository;
    private final BarCodeService barCodeService;
    private final AddToCartService addToCartService;

    /**
     * Validated order/payment state and common PayWay transaction fields shared by both purchase flows.
     */
    private record PurchaseContext(
            Order order,
            Payment existing,
            PaymentMethod paymentMethod,
            BigDecimal amount,
            String amountStr,
            String currency,
            String tranId,
            String reqTime,
            String firstName,
            String lastName,
            String email,
            String phone,
            String customFields
    ) {}

    // ------------------------------------------------------------------
    // Purchase
    // ------------------------------------------------------------------

    @Override
    @Transactional
    @Auditable(actions = AuditActions.CREATE, module = "PAYMENT", description = "Initiated PayWay Purchase")
    public PayWayPurchaseResponse createPurchase(PayWayPurchaseRequest request) {
        PurchaseContext ctx = resolvePurchaseContext(request);
        MultiValueMap<String, Object> form = buildHostedCheckoutForm(ctx);

        String checkoutHtml = payWayClient.purchase(form);

        paymentRepository.save(buildPendingPayment(ctx));

        return new PayWayPurchaseResponse(request.orderId(), ctx.tranId(), checkoutHtml);
    }

    @Override
    @Transactional
    @Auditable(actions = AuditActions.CREATE, module = "PAYMENT", description = "Initiated PayWay QR Purchase")
    public PayWayQrPurchaseResponse createQrPurchase(PayWayPurchaseRequest request) {
        PurchaseContext ctx = resolvePurchaseContext(request);
        Map<String, Object> qrBody = buildQrPurchaseBody(ctx);

        PayWayQrPurchaseResponse rawResponse;
        try {
            rawResponse = payWayClient.generateQr(qrBody);
        } catch (RestClientResponseException e) {
            log.error("PayWay generateQr HTTP {} for orderId: {}, tranId: {}, body: {}",
                    e.getStatusCode(), request.orderId(), ctx.tranId(), e.getResponseBodyAsString(), e);
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "PayWay QR generation failed: " + e.getResponseBodyAsString(),
                    e
            );
        } catch (Exception e) {
            log.error("PayWay generateQr call failed for orderId: {}, tranId: {}",
                    request.orderId(), ctx.tranId(), e);
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "PayWay QR generation failed: " + e.getMessage(),
                    e
            );
        }

        if (rawResponse == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Empty response from PayWay generate-qr");
        }

        String qrString = rawResponse.qrString() != null
                ? rawResponse.qrString()
                : PayWayHashUtil.extractQrPayloadFromDeeplink(rawResponse.abapayDeeplink());

        Payment payment = buildPendingPayment(ctx);
        payment.setBakongMd5(qrString);
        payment.setIsActive(true);
        paymentRepository.saveAndFlush(payment);

        return new PayWayQrPurchaseResponse(
                request.orderId(),
                ctx.tranId(),
                qrString,
                rawResponse.abapayDeeplink(),
                rawResponse.checkoutQrUrl(),
                rawResponse.qrImage(),
                rawResponse.status()
        );
    }

    /** Validates order/payment state and resolves common PayWay transaction fields. */
    private PurchaseContext resolvePurchaseContext(PayWayPurchaseRequest request) {
        Order order = orderRepository.findById(request.orderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + request.orderId()));

        Payment existing = paymentRepository.findByOrder_Id(request.orderId()).orElse(null);
        if (existing != null && existing.getStatus() == PaymentStatus.PAID) {
            throw new IllegalStateException("Order has already been paid: " + order.getId());
        }

        PaymentMethod paymentMethod = request.paymentMethod() != null ? request.paymentMethod() : PaymentMethod.ABA;
        BigDecimal amount = ((order.getTotalAmount() != null) ? order.getTotalAmount() : request.amount())
                .setScale(2, RoundingMode.HALF_UP);

        return new PurchaseContext(
                order,
                existing,
                paymentMethod,
                amount,
                amount.toPlainString(),
                request.currency().toUpperCase(),
                generateCodeNumber.generateCodeGetWay(),
                UTC_FORMATTER.format(Instant.now()),
                Objects.toString(request.firstName(), EMPTY),
                Objects.toString(request.lastName(), EMPTY),
                Objects.toString(request.email(), EMPTY),
                Objects.toString(request.phone(), EMPTY),
                encodeBase64("{\"order_id\":\"" + request.orderId() + "\"}")
        );
    }

    /** Builds signed JSON payload for PayWay /api/payment-gateway/v1/payments/generate-qr. */
    private Map<String, Object> buildQrPurchaseBody(PurchaseContext ctx) {
        String callbackUrl = encodeBase64(properties.callbackUrl());
        String lifetimeStr = String.valueOf(LIFETIME_QR_MINUTES);

        // Exact 19-field hash order required by PayWay /api/payment-gateway/v1/payments/generate-qr
        String hashData = String.join(EMPTY,
                ctx.reqTime(), properties.merchantId(), ctx.tranId(), ctx.amountStr(),
                EMPTY,
                ctx.firstName(), ctx.lastName(), ctx.email(), ctx.phone(),
                PURCHASE_TYPE, OPTION_KHQR,
                callbackUrl, EMPTY,
                ctx.currency(), ctx.customFields(),
                EMPTY, EMPTY,
                lifetimeStr,
                QR_IMAGE_TEMPLATE
        );
        String hash = PayWayHashUtil.hmacSha512(hashData, properties.apiKey());

        return createQrBody(ctx, callbackUrl, hash);
    }

    @NonNull
    private Map<String, Object> createQrBody(PurchaseContext ctx, String callbackUrl, String hash) {
        Map<String, Object> qrBody = new LinkedHashMap<>();
        qrBody.put("req_time", ctx.reqTime());
        qrBody.put("merchant_id", properties.merchantId());
        qrBody.put("tran_id", ctx.tranId());
        qrBody.put("first_name", ctx.firstName());
        qrBody.put("last_name", ctx.lastName());
        qrBody.put("email", ctx.email());
        qrBody.put("phone", ctx.phone());
        qrBody.put("amount", ctx.amount());
        qrBody.put("purchase_type", PURCHASE_TYPE);
        qrBody.put("payment_option", OPTION_KHQR);
        qrBody.put("callback_url", callbackUrl);
        qrBody.put("currency", ctx.currency());
        qrBody.put("custom_fields", ctx.customFields());
        qrBody.put("lifetime", LIFETIME_QR_MINUTES);
        qrBody.put("qr_image_template", QR_IMAGE_TEMPLATE);
        qrBody.put("hash", hash);
        return qrBody;
    }

    /** Builds signed multipart form for PayWay hosted checkout /api/payment-gateway/v1/payments/purchase. */
    private MultiValueMap<String, Object> buildHostedCheckoutForm(PurchaseContext ctx) {
        String returnUrl = encodeBase64(properties.returnUrl());
        String cancelUrl = Objects.toString(properties.cancelUrl(), EMPTY);
        String continueSuccessUrl = Objects.toString(properties.continueSuccessUrl(), EMPTY);
        String skipSuccessPage = "0";

        // Order matters: this is the exact field order PayWay expects for the hash.
        String hashData = String.join(EMPTY,
                ctx.reqTime(), properties.merchantId(), ctx.tranId(), ctx.amountStr(),
                EMPTY,
                EMPTY,
                ctx.firstName(), ctx.lastName(), ctx.email(), ctx.phone(),
                PURCHASE_TYPE, PayWayPaymentServiceImpl.OPTION_KHQR,
                returnUrl, cancelUrl, continueSuccessUrl,
                EMPTY,
                ctx.currency(), ctx.customFields(),
                EMPTY,
                EMPTY,
                PayWayPaymentServiceImpl.LIFETIME_KHQR,
                EMPTY,                                   // additional_params
                EMPTY,                                   // google_pay_token
                skipSuccessPage
        );
        String hash = PayWayHashUtil.hmacSha512(hashData, properties.apiKey());

        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("req_time", ctx.reqTime());
        form.add("merchant_id", properties.merchantId());
        form.add("tran_id", ctx.tranId());
        form.add("amount", ctx.amountStr());
        form.add("currency", ctx.currency());
        form.add("type", PURCHASE_TYPE);
        form.add("payment_option", PayWayPaymentServiceImpl.OPTION_KHQR);
        form.add("firstname", ctx.firstName());
        form.add("lastname", ctx.lastName());
        form.add("email", ctx.email());
        form.add("phone", ctx.phone());
        form.add("return_url", returnUrl);
        form.add("cancel_url", cancelUrl);
        form.add("continue_success_url", continueSuccessUrl);
        form.add("custom_fields", ctx.customFields());
        form.add("lifetime", PayWayPaymentServiceImpl.LIFETIME_KHQR);
        form.add("skip_success_page", skipSuccessPage);
        form.add("hash", hash);
        return form;
    }

    /** Reuses the existing payment row when present, otherwise creates a new one. Not saved. */
    private Payment buildPendingPayment(PurchaseContext ctx) {
        Payment payment = (ctx.existing() != null) ? ctx.existing() : new Payment();
        payment.setOrder(ctx.order());
        payment.setGatewayTransactionId(ctx.tranId());
        payment.setAmount(ctx.amount());
        payment.setPaymentMethod(ctx.paymentMethod());
        payment.setCurrency(ctx.currency());
        payment.setStatus(PaymentStatus.PENDING);
        return payment;
    }

    // ------------------------------------------------------------------
    // Callback
    // ------------------------------------------------------------------

    @Override
    @Transactional
    public void handleCallback(PayWayCallbackRequest request, Map<String, Object> rawBody, String signature) {
        if (request == null || request.tranId() == null || request.tranId().isBlank()) {
            throw new IllegalArgumentException("Invalid PayWay callback payload: missing tran_id");
        }

        log.info("Processing PayWay callback for tran_id: {}, status: {}, apv: {}",
                request.tranId(), request.status(), request.apv());

        Payment payment = paymentRepository
                .findByGatewayTransactionId(request.tranId())
                .orElseThrow(() -> new IllegalArgumentException("Payment not found for tran_id: " + request.tranId()));

        if (payment.getStatus() == PaymentStatus.PAID) {
            log.info("Payment for tran_id: {} is already PAID. Skipping duplicate callback.", request.tranId());
            return;
        }

        if (!"0".equals(request.status())) {
            log.warn("PayWay callback reported non-zero status: {} for tran_id: {}",
                    request.status(), request.tranId());
            markFailed(payment);
            return;
        }

        // Optional currency verification if present in the callback payload
        if (request.paymentCurrency() != null && !request.paymentCurrency().isBlank()
                && !payment.getCurrency().equalsIgnoreCase(request.paymentCurrency())) {
            log.warn("Payment currency mismatch in callback. Expected: {}, Got: {}",
                    payment.getCurrency(), request.paymentCurrency());
            markFailed(payment);
            return;
        }

        // Authoritative verification directly via PayWay check-transaction-2 API
        PayWayCheckTransactionResponse checkResponse = checkTransaction(request.tranId());
        if (checkResponse == null || checkResponse.data() == null) {
            throw new IllegalStateException(
                    "PayWay checkTransaction returned empty data for tran_id: " + request.tranId());
        }

        PayWayCheckTransactionResponse.Data data = checkResponse.data();
        if (!isApproved(data)) {
            log.warn("PayWay checkTransaction returned unapproved state: status={}, code={} for tran_id: {}",
                    data.paymentStatus(), data.paymentStatusCode(), request.tranId());
            markFailed(payment);
            return;
        }

        String reference = firstNonBlank(request.bankRef(), request.apv(), data.apv(), request.tranId());
        completeSuccessfulPayment(payment, reference);
    }

    // ------------------------------------------------------------------
    // Check transaction / payment
    // ------------------------------------------------------------------

    @Override
    public PayWayCheckTransactionResponse checkTransaction(String tranId) {
        String reqTime = UTC_FORMATTER.format(Instant.now());
        String hash = PayWayHashUtil.hmacSha512(reqTime + properties.merchantId() + tranId, properties.apiKey());

        return payWayClient.checkTransaction(reqTime, properties.merchantId(), tranId, hash);
    }

    @Override
    @Transactional
    public PayWayCheckPaymentResponse checkPayment(String tranId) {
        if (tranId == null || tranId.isBlank()) {
            throw new IllegalArgumentException("Transaction ID (tran_id) is required");
        }

        Payment payment = paymentRepository.findByGatewayTransactionId(tranId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for tran_id: " + tranId));

        // 1. Already completed
        if (payment.getStatus() == PaymentStatus.PAID) {
            return checkResponse(payment, payment.getStatus(), payment.getOrder().getOrderStatus(),
                    "Payment has already been completed successfully");
        }

        // 2. Query PayWay check-transaction-2 API
        PayWayCheckTransactionResponse checkResponse;
        try {
            checkResponse = checkTransaction(tranId);
        } catch (Exception e) {
            log.error("PayWay checkTransaction query failed for tran_id: {}", tranId, e);
            return checkResponse(payment, "Unable to verify transaction with PayWay: " + e.getMessage());
        }

        if (checkResponse == null || checkResponse.data() == null) {
            return checkResponse(payment, "No transaction details returned by PayWay");
        }

        PayWayCheckTransactionResponse.Data data = checkResponse.data();

        if (isApproved(data)) {
            completeSuccessfulPayment(payment, firstNonBlank(data.apv(), tranId));
            return checkResponse(payment, PaymentStatus.PAID, OrderStatus.PENDING,
                    "Payment completed successfully");
        }

        if ("DECLINED".equalsIgnoreCase(data.paymentStatus()) || "FAILED".equalsIgnoreCase(data.paymentStatus())) {
            markFailed(payment);
            return checkResponse(payment, PaymentStatus.FAILED, payment.getOrder().getOrderStatus(),
                    "Payment was declined by PayWay");
        }

        return checkResponse(payment, PaymentStatus.PENDING, payment.getOrder().getOrderStatus(),
                "Payment is pending customer authorization");
    }

    @Override
    @Transactional
    public PayWayCheckPaymentResponse checkPaymentByOrderId(UUID orderId) {
        Payment payment = paymentRepository.findByOrder_Id(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for orderId: " + orderId));

        if (payment.getGatewayTransactionId() == null || payment.getGatewayTransactionId().isBlank()) {
            throw new IllegalStateException("Payment for order " + orderId + " does not have a PayWay transaction ID");
        }

        return checkPayment(payment.getGatewayTransactionId());
    }

    // ------------------------------------------------------------------
    // Completion / cancel
    // ------------------------------------------------------------------

    private void completeSuccessfulPayment(Payment payment, String reference) {
        if (payment.getStatus() == PaymentStatus.PAID) {
            return;
        }

        payment.setStatus(PaymentStatus.PAID);
        if (reference != null && !reference.isBlank()) {
            payment.setTransactionReference(reference);
        }
        payment.setPaidAt(LocalDateTime.now());
        paymentRepository.save(payment);

        Order order = payment.getOrder();
        if (order != null) {
            order.setOrderStatus(OrderStatus.PENDING);
            orderRepository.save(order);

            // 1. Clear the buyer's active cart items
            if (order.getUser() != null) {
                addToCartService.clearActiveCartItems(order.getUser());
            }

            // 2. Mark barcodes as sold and decrement product inventory
            orderItemDetailRepository.findByIdOrderId(order.getId())
                    .forEach(item -> {
                        Product product = item.getProduct();
                        if (product != null) {
                            barCodeService.markBarcodesSold(product.getId(), item.getQuantity());
                            int currentStock = Optional.ofNullable(product.getAvailableStock()).orElse(0);
                            product.setAvailableStock(Math.max(0, currentStock - item.getQuantity()));
                            productRepository.save(product);
                        }
                    });
        }
        log.info("PayWay payment successfully completed for order: {}, tranId: {}",
                order != null ? order.getId() : null, payment.getGatewayTransactionId());
    }

    @Override
    @Transactional
    @Auditable(actions = AuditActions.UPDATE, module = "PAYMENT", description = "Cancelled PayWay Payment")
    public void cancelPayment(UUID orderId) {
        Payment payment = paymentRepository
                .findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for order: " + orderId));
        payment.setStatus(PaymentStatus.CANCELLED);
        paymentRepository.save(payment);
    }

    // ------------------------------------------------------------------
    // Small helpers
    // ------------------------------------------------------------------

    private boolean isApproved(PayWayCheckTransactionResponse.Data data) {
        return "APPROVED".equalsIgnoreCase(data.paymentStatus())
                || Integer.valueOf(0).equals(data.paymentStatusCode());
    }

    private void markFailed(Payment payment) {
        payment.setStatus(PaymentStatus.FAILED);
        paymentRepository.save(payment);
    }

    /** Builds the response using the payment's current status and the order's current status. */
    private PayWayCheckPaymentResponse checkResponse(Payment payment, String message) {
        return checkResponse(payment, payment.getStatus(), payment.getOrder().getOrderStatus(), message);
    }

    private PayWayCheckPaymentResponse checkResponse(
            Payment payment, PaymentStatus paymentStatus, OrderStatus orderStatus, String message) {
        Order order = payment.getOrder();
        return new PayWayCheckPaymentResponse(
                order.getId(),
                order.getOrderNumber(),
                payment.getGatewayTransactionId(),
                paymentStatus,
                orderStatus,
                payment.getAmount(),
                payment.getCurrency(),
                payment.getTransactionReference(),
                payment.getPaidAt(),
                message
        );
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private String encodeBase64(String value) {
        if (value == null || value.isBlank()) return EMPTY;
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
}
