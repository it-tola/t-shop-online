package com.it_tola.tola_store.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Body for POST /api/payment-gateway/v1/payments/check-transaction-2 */
public record CheckTransactionRequest(
        @JsonProperty("req_time") String reqTime,
        @JsonProperty("merchant_id") String merchantId,
        @JsonProperty("tran_id") String tranId,
        @JsonProperty("hash") String hash) {
}
