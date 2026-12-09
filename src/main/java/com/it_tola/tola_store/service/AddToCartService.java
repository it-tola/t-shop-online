package com.it_tola.tola_store.service;

import com.it_tola.tola_store.common.entity.User;
import com.it_tola.tola_store.dto.AddToCardDto;
import com.it_tola.tola_store.dto.OrderCartItemDto;

import java.util.List;
import java.util.UUID;

public interface AddToCartService {

    void addToCart(AddToCardDto addToCardDto);

    void clearActiveCartItems(User user);

    List<OrderCartItemDto> getCartItems(UUID userId);

    List<OrderCartItemDto> getOrderCartItemDetails();

    List<OrderCartItemDto> getOrderCartItemDetailsByUser(UUID userId);
}
