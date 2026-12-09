package com.it_tola.tola_store.dto.response;

import com.it_tola.tola_store.common.enums.OrderStatus;
import com.it_tola.tola_store.dto.auth.AuthResponse;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record OrderDetailResponse(
        UUID orderId,
        String orderNumber,
        LocalDateTime orderDate,
        OrderStatus orderStatus,
        BigDecimal totalAmount,
        AuthResponse authResponse,
        List<OrderItemResponse> items,
        PaymentResponse payment
) {}