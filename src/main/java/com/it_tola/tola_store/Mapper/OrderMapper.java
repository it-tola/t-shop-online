package com.it_tola.tola_store.Mapper;

import com.it_tola.tola_store.common.entity.Order;
import com.it_tola.tola_store.common.entity.OrderItemDetail;
import com.it_tola.tola_store.dto.OrderDto;
import com.it_tola.tola_store.dto.OrderItemDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    OrderMapper INSTANCE = Mappers.getMapper(OrderMapper.class);

    @Mapping(target = "totalAmount", source = "totalAmount")
    @Mapping(target = "user.id", source = "userId")
    Order toEntity(OrderDto orderDto);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "orderStatus", source = "orderStatus")
    @Mapping(target = "orderNumber", source = "orderNumber")
    @Mapping(target = "isActive", source = "isActive")
    @Mapping(target = "createdAt", source = "createdAt")
    @Mapping(target = "updatedAt", source = "updatedAt")
    @Mapping(target = "orderItems", source = "orderItemDetails")
    OrderDto toDto(Order order);

    @Mapping(target = "orderId", source = "id.orderId")
    @Mapping(target = "productId", source = "id.productId")
    OrderItemDto toItemDto(OrderItemDetail detail);

    List<OrderItemDto> toItemDtoList(List<OrderItemDetail> details);
}