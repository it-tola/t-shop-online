package com.it_tola.tola_store.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;


@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderCartItemDto {

    private String orderNumber;
    private String orderStatus;
    private BigDecimal totalAmount;

    private String firstName;
    private String lastName;
    private String email;

    private UUID cartId;

    private UUID cartItemId;
    private Integer quantity;

    private String productName;
    private String productId;
    private String thumbnail;
    private BigDecimal salePrice;
    private BigDecimal subtotal;
}