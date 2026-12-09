package com.it_tola.tola_store.dto.response;

import com.it_tola.tola_store.common.enums.PaymentMethod;
import com.it_tola.tola_store.common.enums.PaymentStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record PaymentResponse(
        UUID paymentId,
        BigDecimal paidAmount,
        PaymentStatus paymentStatus,
        String transactionReference,
        String gatewayTransactionId,
        String bakongMd5,
        String currency,
        LocalDateTime paidDate,
        PaymentMethod paymentMethod
) {}