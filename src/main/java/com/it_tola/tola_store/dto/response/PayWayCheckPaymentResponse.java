package com.it_tola.tola_store.dto.response;

import com.it_tola.tola_store.common.enums.OrderStatus;
import com.it_tola.tola_store.common.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record PayWayCheckPaymentResponse(
        UUID orderId,
        String orderNumber,
        String tranId,
        PaymentStatus paymentStatus,
        OrderStatus orderStatus,
        BigDecimal amount,
        String currency,
        String apv,
        LocalDateTime paidAt,
        String message
) {
}

