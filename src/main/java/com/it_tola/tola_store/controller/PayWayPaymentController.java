package com.it_tola.tola_store.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.it_tola.tola_store.data.SingleResponse;
import com.it_tola.tola_store.dto.request.PayWayCallbackRequest;
import com.it_tola.tola_store.dto.request.PayWayPurchaseRequest;
import com.it_tola.tola_store.dto.response.PayWayCheckPaymentResponse;
import com.it_tola.tola_store.dto.response.PayWayPurchaseResponse;
import com.it_tola.tola_store.dto.response.PayWayQrPurchaseResponse;
import com.it_tola.tola_store.service.PayWayPaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/payments/payway")
@RequiredArgsConstructor
public class PayWayPaymentController {

    private final PayWayPaymentService service;
    private final ObjectMapper objectMapper;

    /**
     * 1.1 Create PayWay KHQR / Deeplink payment
     * POST /payments/payway/purchase/qr
     */
    @PostMapping("/purchase/qr")
    public ResponseEntity<SingleResponse<PayWayQrPurchaseResponse>> purchaseQr(@Valid @RequestBody PayWayPurchaseRequest request) {
        log.info("Initiating PayWay QR purchase for orderId: {}", request.orderId());
        PayWayQrPurchaseResponse response = service.createQrPurchase(request);

        return ResponseEntity.ok(
                SingleResponse.success("Successfully generated KHQR code", response)
        );
    }

    /**
     * 1. Create PayWay payment (Initiate Hosted Checkout)
     * POST /payments/payway/purchase
     */
    @PostMapping("/purchase")
    public ResponseEntity<SingleResponse<PayWayPurchaseResponse>> purchase(@Valid @RequestBody PayWayPurchaseRequest request) {
        log.info("Initiating PayWay purchase for orderId: {}", request.orderId());
        PayWayPurchaseResponse response = service.createPurchase(request);

        return ResponseEntity.ok(
                SingleResponse.success("Successfully created PayWay payment", response)
        );
    }

    /**
     * 2. Check / Verify transaction status with PayWay & complete payment if approved
     * GET or POST /payments/payway/check-payment/{tranId}
     */
    @RequestMapping(value = "/check-payment/{tranId}", method = {RequestMethod.GET, RequestMethod.POST})
    public ResponseEntity<SingleResponse<PayWayCheckPaymentResponse>> checkPayment(@PathVariable String tranId) {
        log.info("Checking PayWay payment status for tranId: {}", tranId);
        PayWayCheckPaymentResponse response = service.checkPayment(tranId);

        return ResponseEntity.ok(
                SingleResponse.success(response.message(), response)
        );
    }

    /**
     * 2.1 Check / Verify transaction status by Order UUID & complete payment if approved
     * GET or POST /payments/payway/check-payment-by-order/{orderId}
     */
    @RequestMapping(value = "/check-payment-by-order/{orderId}", method = {RequestMethod.GET, RequestMethod.POST})
    public ResponseEntity<SingleResponse<PayWayCheckPaymentResponse>> checkPaymentByOrderId(@PathVariable UUID orderId) {
        log.info("Checking PayWay payment status for orderId: {}", orderId);
        PayWayCheckPaymentResponse response = service.checkPaymentByOrderId(orderId);

        return ResponseEntity.ok(
                SingleResponse.success(response.message(), response)
        );
    }

    /**
     * 3. PayWay Webhook / Instant Payment Notification (IPN)
     * POST /payments/payway/callback
     * <p>
     * MUST be publicly accessible without JWT filter.
     * Accepts both JSON and Form-UrlEncoded/Multipart formats.
     */
    @PostMapping(value = "/callback", consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_FORM_URLENCODED_VALUE, MediaType.MULTIPART_FORM_DATA_VALUE})
    public ResponseEntity<SingleResponse<Map<String, Object>>> callback(
            @RequestBody(required = false) String rawBody,
            @RequestParam(required = false) Map<String, String> formParams,
            @RequestHeader(value = "X-PAYWAY-HMAC-SHA512", required = false) String signature) {

        log.info("PayWay callback received. Signature header present: {}", signature != null);

        try {
            Map<String, Object> rawFields;
            PayWayCallbackRequest callbackRequest;

            if (rawBody != null && !rawBody.isBlank() && rawBody.trim().startsWith("{")) {
                rawFields = objectMapper.readValue(rawBody, new TypeReference<>() {
                });
                callbackRequest = objectMapper.convertValue(rawFields, PayWayCallbackRequest.class);
            } else if (formParams != null && !formParams.isEmpty()) {
                rawFields = new java.util.HashMap<>(formParams);
                callbackRequest = objectMapper.convertValue(rawFields, PayWayCallbackRequest.class);
            } else {
                log.warn("Empty payload received in PayWay callback");
                return ResponseEntity.badRequest().body(
                        SingleResponse.success(false, "Empty payload", HttpStatus.BAD_REQUEST, Map.of("status", 1))
                );
            }

            String resolvedSignature = (signature != null && !signature.isBlank())
                    ? signature
                    : (String) rawFields.get("hash");

            service.handleCallback(callbackRequest, rawFields, resolvedSignature);

            return ResponseEntity.ok(
                    SingleResponse.success("Callback processed successfully", Map.of("status", 0))
            );

        } catch (SecurityException e) {
            log.error("PayWay signature verification failed: {}", e.getMessage());
            return ResponseEntity.status(403).body(
                    SingleResponse.success(false, "Invalid signature", HttpStatus.FORBIDDEN, Map.of("status", 1))
            );
        } catch (IllegalArgumentException e) {
            log.error("Resource error processing PayWay callback: {}", e.getMessage());
            return ResponseEntity.badRequest().body(
                    SingleResponse.success(false, e.getMessage(), HttpStatus.BAD_REQUEST, Map.of("status", 1))
            );
        } catch (Exception e) {
            log.error("Unexpected error handling PayWay callback", e);
            return ResponseEntity.internalServerError().body(
                    SingleResponse.success(false, "Internal server error", HttpStatus.INTERNAL_SERVER_ERROR, Map.of("status", 1))
            );
        }
    }

    /**
     * 4. Cancel payment
     * POST /payments/payway/cancel/{orderId}
     */
    @PostMapping("/cancel/{orderId}")
    public ResponseEntity<SingleResponse<Void>> cancelPayment(@PathVariable UUID orderId) {
        log.info("Cancelling payment for orderId: {}", orderId);
        service.cancelPayment(orderId);

        return ResponseEntity.ok(
                SingleResponse.success("Payment cancelled successfully", null)
        );
    }
}
