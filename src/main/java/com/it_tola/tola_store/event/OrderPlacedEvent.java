package com.it_tola.tola_store.event;

import java.math.BigDecimal;
import java.util.List;

public record OrderPlacedEvent(
        Long orderId,
        String orderNumber,
        Long userId,
        BigDecimal totalAmount,
        List<Item> items) {

    public record Item(Long productId, int quantity, BigDecimal totalPrice) {}
}