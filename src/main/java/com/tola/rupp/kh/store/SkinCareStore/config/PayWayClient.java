package com.tola.rupp.kh.store.SkinCareStore.config;

import com.tola.rupp.kh.store.SkinCareStore.config.property.AbaPaywayProperties;
import com.tola.rupp.kh.store.SkinCareStore.dto.response.PayWayCheckTransactionResponse;
import com.tola.rupp.kh.store.SkinCareStore.dto.response.PayWayQrPurchaseResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class PayWayClient {

    private final RestClient restClient;

    public PayWayClient(AbaPaywayProperties properties) {
        this.restClient = RestClient.builder()
                .baseUrl(properties.baseUrl())
                .build();
    }

    /**
     * Hosted checkout purchase (returns HTML page)
     */
    public String purchase(MultiValueMap<String, Object> form) {
        return restClient.post()
                .uri("api/payment-gateway/v1/payments/purchase")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .accept(MediaType.TEXT_HTML)
                .body(form)
                .retrieve()
                .body(String.class);
    }

    /**
     * Generate dynamic KHQR / DeepLink via ABA PayWay QR API v1 (JSON).
     * Endpoint: api/payment-gateway/v1/payments/generate-qr
     */
    public PayWayQrPurchaseResponse generateQr(Map<String, Object> body) {
        return restClient.post()
                .uri("api/payment-gateway/v1/payments/generate-qr")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(PayWayQrPurchaseResponse.class);
    }

    /**
     * Legacy QR Code / DeepLink purchase via /payments/purchase
     */
    public PayWayQrPurchaseResponse purchaseQr(MultiValueMap<String, Object> form) {
        return restClient.post()
                .uri("api/payment-gateway/v1/payments/purchase")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .accept(MediaType.APPLICATION_JSON)
                .body(form)
                .retrieve()
                .body(PayWayQrPurchaseResponse.class);
    }

    /**
     * Verify payment status directly with PayWay
     */
    public PayWayCheckTransactionResponse checkTransaction(
            String reqTime, String merchantId, String tranId, String hash) {

        Map<String, String> body = Map.of(
                "req_time", reqTime,
                "merchant_id", merchantId,
                "tran_id", tranId,
                "hash", hash
        );

        return restClient.post()
                .uri("api/payment-gateway/v1/payments/check-transaction-2")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(PayWayCheckTransactionResponse.class);
    }

}