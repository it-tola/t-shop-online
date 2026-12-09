package com.it_tola.tola_store.Mapper;


import com.it_tola.tola_store.common.entity.Order;
import com.it_tola.tola_store.common.entity.OrderItemDetail;
import com.it_tola.tola_store.common.entity.Payment;
import com.it_tola.tola_store.common.entity.User;
import com.it_tola.tola_store.dto.auth.AuthResponse;
import com.it_tola.tola_store.dto.response.OrderDetailResponse;
import com.it_tola.tola_store.dto.response.OrderItemResponse;
import com.it_tola.tola_store.dto.response.PaymentResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface OrderIteamMapper {

    @Mapping(target = "orderId", source = "order.id")
    @Mapping(target = "orderDate", source = "order.createdAt")
    @Mapping(target = "authResponse", source = "order.user")
    @Mapping(target = "items", source = "order.orderItemDetails")
    @Mapping(target = "payment", source = "payment")
    OrderDetailResponse toOrderDetailResponse(Order order, Payment payment);

    @Mapping(target = "userId", source = "id")
    @Mapping(target = "address", ignore = true)
    @Mapping(target = "addresses", ignore = true)
    AuthResponse toCustomerResponse(User user);

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "salePrice", source = "product.salePrice")
    @Mapping(target = "discountPrice", source = "product.discountPrice")
    OrderItemResponse toOrderItemResponse(OrderItemDetail item);

    List<OrderItemResponse> toOrderItemResponses(List<OrderItemDetail> items);

    @Mapping(target = "paymentId", source = "id")
    @Mapping(target = "paidAmount", source = "amount")
    @Mapping(target = "paymentStatus", source = "status")
    @Mapping(target = "paidDate", source = "paidAt")
    @Mapping(target = "paymentMethod", source = "paymentMethod")
    PaymentResponse toPaymentResponse(Payment payment);
}