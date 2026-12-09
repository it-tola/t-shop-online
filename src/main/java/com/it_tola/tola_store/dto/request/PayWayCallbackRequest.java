package com.it_tola.tola_store.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

public record PayWayCallbackRequest(

        @JsonProperty("tran_id")
        String tranId,

        String apv,

        String status,

        @JsonProperty("return_params")
        String returnParams,

        @JsonProperty("original_amount")
        BigDecimal originalAmount,

        @JsonProperty("original_currency")
        String originalCurrency,

        @JsonProperty("payment_amount")
        BigDecimal paymentAmount,

        @JsonProperty("payment_currency")
        String paymentCurrency,

        @JsonProperty("total_amount")
        BigDecimal totalAmount,

        @JsonProperty("discount_amount")
        BigDecimal discountAmount,

        @JsonProperty("transaction_date")
        String transactionDate,

        @JsonProperty("first_name")
        String firstName,

        @JsonProperty("last_name")
        String lastName,

        String email,

        String phone,

        @JsonProperty("bank_ref")
        String bankRef,

        @JsonProperty("payment_type")
        String paymentType,

        @JsonProperty("payer_account")
        String payerAccount,

        @JsonProperty("bank_name")
        String bankName,

        @JsonProperty("card_source")
        String cardSource
) {
}