package com.tola.rupp.kh.store.SkinCareStore.Mapper;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.CartItem;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Order;
import com.tola.rupp.kh.store.SkinCareStore.dto.OrderCartItemDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

@Mapper
public interface AddToCardMapper {

    AddToCardMapper INSTANCE = Mappers.getMapper(AddToCardMapper.class);

//    @Mapping(target = "orderNumber", ignore = true)
//    @Mapping(target = "orderStatus", ignore = true)
//    @Mapping(target = "totalAmount", ignore = true)
    @Mapping(target = "firstName", source = "cart.user.firstName")
    @Mapping(target = "lastName", source = "cart.user.lastName")
    @Mapping(target = "email", source = "cart.user.email")
    @Mapping(target = "cartId", source = "cart.id")
    @Mapping(target = "cartItemId", source = "id")
    @Mapping(target = "quantity", source = "quantity")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "salePrice", source = "product.salePrice")
    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "thumbnail",source = "product.thumbnail")
    @Mapping(target = "subtotal", expression = "java(cartItem.getQuantity() != null && cartItem.getProduct().getSalePrice() != null " +
            "? cartItem.getProduct().getSalePrice().multiply(java.math.BigDecimal.valueOf(cartItem.getQuantity())) : null)")
    OrderCartItemDto toDto(CartItem cartItem);

    // For order-history view — order + cart item combined
    @Mapping(target = "orderNumber", source = "order.orderNumber")
    @Mapping(target = "orderStatus", source = "order.orderStatus")
    @Mapping(target = "totalAmount", source = "order.totalAmount")
    @Mapping(target = "firstName", source = "order.user.firstName")
    @Mapping(target = "lastName", source = "order.user.lastName")
    @Mapping(target = "email", source = "order.user.email")
    @Mapping(target = "cartId", source = "cartItem.cart.id")
    @Mapping(target = "cartItemId", source = "cartItem.id")
    @Mapping(target = "quantity", source = "cartItem.quantity")
    @Mapping(target = "productName", source = "cartItem.product.name")
    @Mapping(target = "salePrice", source = "cartItem.product.salePrice")
    @Mapping(target = "subtotal", expression = "java(cartItem.getQuantity() != null && cartItem.getProduct().getSalePrice() != null " +
            "? cartItem.getProduct().getSalePrice().multiply(java.math.BigDecimal.valueOf(cartItem.getQuantity())) : null)")
    OrderCartItemDto toDto(Order order, CartItem cartItem);
}