package com.it_tola.tola_store.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItemResponse(
        UUID productId,
        String productName,
        Integer quantity,
        BigDecimal totalPrice,
        BigDecimal salePrice,
        BigDecimal discountPrice
) {}