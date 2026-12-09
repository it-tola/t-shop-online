package com.it_tola.tola_store.dto.response;

public record PaymentStatusResponse(
        String tranId,
        String orderId,
        String orderStatus) {   // PENDING | PAID | UNKNOWN
}
