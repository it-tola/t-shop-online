package com.it_tola.tola_store.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
public class CashPaymentRequest {

    private @NotNull UUID orderId;
    private @NotNull @Positive BigDecimal cashReceived;
    private String currency;
    private String gatewayTransactionId;

}
