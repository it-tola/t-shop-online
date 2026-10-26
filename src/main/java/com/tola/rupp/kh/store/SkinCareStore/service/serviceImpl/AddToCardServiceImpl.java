package com.tola.rupp.kh.store.SkinCareStore.service.serviceImpl;

import com.tola.rupp.kh.store.SkinCareStore.Mapper.AddToCardMapper;
import com.tola.rupp.kh.store.SkinCareStore.Repository.*;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.*;
import com.tola.rupp.kh.store.SkinCareStore.dto.AddToCardDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.OrderCartItemDto;
import com.tola.rupp.kh.store.SkinCareStore.exception.ResourceNotFoundException;
import com.tola.rupp.kh.store.SkinCareStore.audit.annotation.Auditable;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.AuditActions;
import com.tola.rupp.kh.store.SkinCareStore.service.AddToCartService;
import lombok.RequiredArgsConstructor;
import lombok.ToString;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@ToString
public class AddToCardServiceImpl implements AddToCartService {
    private final CardRepository cardRepository;
    private final CardItemDetailRepository cardItemDetailRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    @Override
    @Transactional
    @Auditable(actions = AuditActions.CREATE, module = "CART", description = "Added Item to Cart")
    public void addToCart( AddToCardDto addToCardDto) {
        User user = userRepository
                .findById(addToCardDto.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + addToCardDto.getUserId()));

        Product product = productRepository
                .findById(addToCardDto.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + addToCardDto.getProductId()));

        Cart cart = cardRepository.findByUser(user).orElseGet(() -> {
            Cart card = Cart.builder()
                    .user(user)
                    .build();
            return cardRepository.save(card);
        });

        int quantity = (addToCardDto.getQuantity() != null && addToCardDto.getQuantity() > 0)
                ? addToCardDto.getQuantity()
                : 1;

        Optional<CartItem> andProduct = cardItemDetailRepository
                .findByCartAndProduct(cart, product);

        CartItem cartItem;
        if (andProduct.isPresent()) {
            cartItem = andProduct.get();
            if (Boolean.TRUE.equals(cartItem.getIsActive())) {
                cartItem.setQuantity(cartItem.getQuantity() + quantity);
            } else {
                cartItem.setQuantity(quantity);
            }
            cartItem.setIsActive(true);
            cartItem.setUpdatedAt(LocalDate.now());
        } else {
            cartItem = CartItem.builder()
                    .cart(cart)
                    .product(product)
                    .quantity(quantity)
                    .build();
            cartItem.setIsActive(true);
            cartItem.setCreatedAt(LocalDate.now());
            cartItem.setUpdatedAt(LocalDate.now());
        }
        cardItemDetailRepository.save(cartItem);
    }

    // AddToCardServiceImpl
    @Override
    @Transactional
    @Auditable(actions = AuditActions.DELETE, module = "CART", description = "Cleared Cart Items")
    public void clearActiveCartItems(User user) {
        List<CartItem> items = cardItemDetailRepository.findByCart_UserAndIsActiveTrue(user);
        items.forEach(ci -> {
            ci.setIsActive(false);
            ci.setUpdatedAt(LocalDate.now());
        });
        cardItemDetailRepository.saveAll(items);
    }

//    @Override
//    @Transactional(readOnly = true)
//    public List<OrderCartItemDto> getCartItems(UUID userId) {
//        User user = userRepository.findById(userId)
//                .orElseThrow(() -> new ResourceNotFoundException("user not found" + userId));
//        return cardItemDetailRepository.findByCart_User_Id(user.getId())
//                .stream()
//                .map(AddToCardMapper.INSTANCE::toDto)
//                .toList();
//    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderCartItemDto> getCartItems(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("user not found" + userId));
        // Defensive query: excludes products already paid in a completed order,
        // even if isActive was never set to false due to a missed payment callback.
        return cardItemDetailRepository.findActiveUnpaidCartItems(user.getId())
                .stream()
                .map(AddToCardMapper.INSTANCE::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderCartItemDto> getOrderCartItemDetails() {
        List<Order> orders = orderRepository.findAllByOrderByCreatedAtDesc();
        return buildDtoList(orders);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderCartItemDto> getOrderCartItemDetailsByUser(UUID userId) {
        List<Order> orders = orderRepository.findByUser_IdOrderByCreatedAtDesc(userId);
        return buildDtoList(orders);
    }

    private List<OrderCartItemDto> buildDtoList(List<Order> orders) {
        return orders.stream()
                .flatMap(order -> {
                    List<CartItem> cartItems = cardItemDetailRepository.findByCart_User_Id(order.getUser().getId());
                    return cartItems.stream()
                            .map(cartItem -> AddToCardMapper.INSTANCE.toDto(order, cartItem));
                }).toList();
    }

}
