package com.tola.rupp.kh.store.SkinCareStore.Mapper;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.*;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.OrderStatus;
import com.tola.rupp.kh.store.SkinCareStore.dto.ReportOrderDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ReportOrderMapper {

    @Mapping(target = "orderId", source = "order.id")
    @Mapping(target = "orderNumber", source = "order.orderNumber")
    @Mapping(target = "orderStatus", expression = "java(order.getOrderStatus() != null ? order.getOrderStatus().name() : null)")
    @Mapping(target = "userId", source = "order.user.id")
    @Mapping(target = "username", expression = "java(resolveUsername(order.getUser()))")
    @Mapping(target = "orderDate", source = "order.createdAt")

    @Mapping(target = "productId", source = "item.product.id")
    @Mapping(target = "productName", source = "item.product.name")
    @Mapping(target = "imageUrl", source = "item.product.thumbnail")
    @Mapping(target = "quantity", source = "item.quantity")
    @Mapping(target = "totalPrice", source = "item.totalPrice")

    @Mapping(target = "paymentStatus", expression = "java(resolvePaymentStatus(order, payment))")
    @Mapping(target = "paymentMethod", expression = "java(payment != null ? payment.getPaymentMethod() : null)")
    @Mapping(target = "paymentMethodName", expression = "java(payment != null && payment.getPaymentMethod() != null ? payment.getPaymentMethod().getDisplayName() : null)")

    @Mapping(target = "address", expression = "java(address != null ? address.getAddress() : null)")
    @Mapping(target = "recipientName", expression = "java(address != null ? address.getRecipientName() : null)")
    @Mapping(target = "recipientPhone", expression = "java(address != null ? address.getPhoneNumber() : null)")
    ReportOrderDto toDto(Order order, OrderItemDetail item, Payment payment, Addresses address);

    default String resolveUsername(User user) {
        if (user == null) return null;
        String first = user.getFirstName() != null ? user.getFirstName().trim() : "";
        String last = user.getLastName() != null ? user.getLastName().trim() : "";
        String full = (first + " " + last).trim();
        return !full.isEmpty() ? full : user.getEmail();
    }

    default String resolvePaymentStatus(Order order, Payment payment) {
        if (payment != null && payment.getStatus() != null) {
            return payment.getStatus().name();
        }
        if (order != null && order.getOrderStatus() == OrderStatus.PAID) {
            return "PAID";
        }
        return "UNPAID";
    }
}
