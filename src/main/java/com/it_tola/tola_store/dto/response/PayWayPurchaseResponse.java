    package com.it_tola.tola_store.dto.response;

    import java.util.UUID;

    public record PayWayPurchaseResponse(
            UUID orderId,
            String tranId,
            String checkoutHtml
    ) {
    }
