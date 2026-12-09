package com.it_tola.tola_store.dto;

import java.math.BigDecimal;

/** Description-only line item. PayWay does not use it for price calculation. */
public record ItemDto(
        String name,
        int quantity,
        BigDecimal price) {
}