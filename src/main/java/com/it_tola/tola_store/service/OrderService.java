package com.it_tola.tola_store.service;

import com.it_tola.tola_store.common.entity.Order;
import com.it_tola.tola_store.dto.OrderDto;
import com.it_tola.tola_store.dto.ReportOrderDto;
import com.it_tola.tola_store.dto.response.OrderDetailResponse;

import java.util.List;
import java.util.UUID;

public interface OrderService {
    OrderDto orderProduct(OrderDto orderDto);

    List<OrderDto> orderProducts(OrderDto orderDto);

    List<ReportOrderDto> getOrderReport();

    List<ReportOrderDto> findByUserOrderReport(UUID userId);

    Order updateStatusOrder(UUID id, Order order);

    OrderDetailResponse getOrderDetail(UUID orderId);
}
