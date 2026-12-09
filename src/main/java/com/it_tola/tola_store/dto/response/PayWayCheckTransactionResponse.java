package com.it_tola.tola_store.dto.response;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PayWayCheckTransactionResponse(
        Data data,
        Status status
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Data(

            @JsonProperty("payment_status_code")
            @JsonAlias({"payment_status_code", "paymentStatusCode", "status_code", "statusCode"})
            Integer paymentStatusCode,

            @JsonProperty("total_amount")
            @JsonAlias({"total_amount", "amount", "totalAmount"})
            BigDecimal totalAmount,

            @JsonProperty("original_amount")
            @JsonAlias({"original_amount", "originalAmount"})
            BigDecimal originalAmount,

            @JsonProperty("refund_amount")
            @JsonAlias({"refund_amount", "refundAmount"})
            BigDecimal refundAmount,

            @JsonProperty("discount_amount")
            @JsonAlias({"discount_amount", "discountAmount"})
            BigDecimal discountAmount,

            @JsonProperty("payment_amount")
            @JsonAlias({"payment_amount", "amount", "paymentAmount"})
            BigDecimal paymentAmount,

            @JsonProperty("payment_currency")
            @JsonAlias({"payment_currency", "currency", "paymentCurrency"})
            String paymentCurrency,

            @JsonProperty("apv")
            String apv,

            @JsonProperty("payment_status")
            @JsonAlias({"payment_status", "paymentStatus", "status"})
            String paymentStatus,

            @JsonProperty("transaction_date")
            @JsonAlias({"transaction_date", "transactionDate"})
            String transactionDate,

            @JsonProperty("tran_id")
            @JsonAlias({"tran_id", "tranId"})
            String tranId
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Status(

            @JsonProperty("code")
            String code,

            @JsonProperty("message")
            String message,

            @JsonProperty("tran_id")
            @JsonAlias({"tran_id", "tranId"})
            String tranId
    ) {
    }
}
