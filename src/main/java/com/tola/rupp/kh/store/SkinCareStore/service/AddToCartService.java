package com.tola.rupp.kh.store.SkinCareStore.service;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.User;
import com.tola.rupp.kh.store.SkinCareStore.dto.AddToCardDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.OrderCartItemDto;

import java.util.List;
import java.util.UUID;

public interface AddToCartService {

    void addToCart(AddToCardDto addToCardDto);

    void clearActiveCartItems(User user);

    List<OrderCartItemDto> getCartItems(UUID userId);

    List<OrderCartItemDto> getOrderCartItemDetails();

    List<OrderCartItemDto> getOrderCartItemDetailsByUser(UUID userId);
}
