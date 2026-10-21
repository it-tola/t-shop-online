package com.tola.rupp.kh.store.SkinCareStore.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

public record PayWayCheckTransactionResponse(Data data, Status status) {

    public record Data(

            @JsonProperty("payment_status_code")
            Integer paymentStatusCode,

            @JsonProperty("total_amount")
            BigDecimal totalAmount,

            @JsonProperty("original_amount")
            BigDecimal originalAmount,

            @JsonProperty("refund_amount")
            BigDecimal refundAmount,

            @JsonProperty("discount_amount")
            BigDecimal discountAmount,

            @JsonProperty("payment_amount")
            BigDecimal paymentAmount,

            @JsonProperty("payment_currency")
            String paymentCurrency,

            String apv,

            @JsonProperty("payment_status")
            String paymentStatus,

            @JsonProperty("transaction_date")
            String transactionDate
    ) {
    }
    public record Status(

            String code,

            String message,

            @JsonProperty("tran_id")
            String tranId
    ) {
    }
}