package com.tola.rupp.kh.store.SkinCareStore.dto;

import com.tola.rupp.kh.store.SkinCareStore.common.enums.PaymentMethod;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReportOrderDto {

    private UUID orderId;
    private String orderNumber;
    private String orderStatus;

    private UUID productId;
    private String productName;
    private String imageUrl;

    private Integer quantity;
    private BigDecimal totalPrice;

    private String paymentStatus;

    private PaymentMethod paymentMethod;
    private String paymentMethodName;

    private UUID userId;
    private String username;

    private LocalDateTime orderDate;

    private String address;
    private String recipientName;
    private String recipientPhone;
}