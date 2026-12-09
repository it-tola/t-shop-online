package com.it_tola.tola_store.service.serviceImpl;

import com.it_tola.tola_store.Repository.*;
import com.it_tola.tola_store.common.entity.Cart;
import com.it_tola.tola_store.common.entity.CartItem;
import com.it_tola.tola_store.common.entity.Product;
import com.it_tola.tola_store.common.entity.User;
import com.it_tola.tola_store.dto.AddToCardDto;
import com.it_tola.tola_store.dto.OrderCartItemDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AddToCardServiceImplTest {

    @Mock
    private CardRepository cardRepository;

    @Mock
    private CardItemDetailRepository cardItemDetailRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private AddToCardServiceImpl addToCardService;

    private User user;
    private Cart cart;
    private Product product;
    private UUID userId;
    private UUID productId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        productId = UUID.randomUUID();

        user = User.builder()
                .id(userId)
                .email("user@example.com")
                .firstName("John")
                .lastName("Doe")
                .build();

        cart = Cart.builder()
                .id(UUID.randomUUID())
                .user(user)
                .build();

        product = Product.builder()
                .id(productId)
                .name("Hydrating Face Cream")
                .salePrice(BigDecimal.valueOf(25.00))
                .build();
    }

    @Test
    @DisplayName("addToCart sets isActive=true when adding a brand new item")
    void addToCart_newItem_savesWithActiveTrue() {
        AddToCardDto dto = new AddToCardDto();
        dto.setUserId(userId);
        dto.setProductId(productId);
        dto.setQuantity(2);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cardRepository.findByUser(user)).thenReturn(Optional.of(cart));
        when(cardItemDetailRepository.findByCartAndProduct(cart, product)).thenReturn(Optional.empty());

        addToCardService.addToCart(dto);

        ArgumentCaptor<CartItem> captor = ArgumentCaptor.forClass(CartItem.class);
        verify(cardItemDetailRepository).save(captor.capture());

        CartItem saved = captor.getValue();
        assertThat(saved.getCart()).isEqualTo(cart);
        assertThat(saved.getProduct()).isEqualTo(product);
        assertThat(saved.getQuantity()).isEqualTo(2);
        assertThat(saved.getIsActive()).isTrue();
    }

    @Test
    @DisplayName("addToCart reactivates item when re-adding a previously paid/inactive item")
    void addToCart_existingInactiveItem_reactivatesItem() {
        AddToCardDto dto = new AddToCardDto();
        dto.setUserId(userId);
        dto.setProductId(productId);
        dto.setQuantity(1);

        CartItem inactiveItem = CartItem.builder()
                .id(UUID.randomUUID())
                .cart(cart)
                .product(product)
                .quantity(3)
                .build();
        inactiveItem.setIsActive(false);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cardRepository.findByUser(user)).thenReturn(Optional.of(cart));
        when(cardItemDetailRepository.findByCartAndProduct(cart, product)).thenReturn(Optional.of(inactiveItem));

        addToCardService.addToCart(dto);

        verify(cardItemDetailRepository).save(inactiveItem);
        assertThat(inactiveItem.getQuantity()).isEqualTo(1);
        assertThat(inactiveItem.getIsActive()).isTrue();
    }

    @Test
    @DisplayName("getCartItems queries findByCart_User_IdAndIsActiveTrue and returns active items")
    void getCartItems_returnsActiveCartItems() {
        CartItem activeItem = CartItem.builder()
                .id(UUID.randomUUID())
                .cart(cart)
                .product(product)
                .quantity(2)
                .build();
        activeItem.setIsActive(true);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(cardItemDetailRepository.findByCart_User_IdAndIsActiveTrue(userId))
                .thenReturn(List.of(activeItem));

        List<OrderCartItemDto> results = addToCardService.getCartItems(userId);

        assertThat(results).hasSize(1);
        assertThat(results.getFirst().getProductName()).isEqualTo("Hydrating Face Cream");
        assertThat(results.getFirst().getQuantity()).isEqualTo(2);
        assertThat(results.getFirst().getSalePrice()).isEqualTo(BigDecimal.valueOf(25.00));
        assertThat(results.getFirst().getSubtotal()).isEqualTo(BigDecimal.valueOf(50.00));
    }

    @Test
    @DisplayName("clearActiveCartItems marks all active cart items as inactive")
    void clearActiveCartItems_marksItemsInactive() {
        CartItem activeItem1 = CartItem.builder().id(UUID.randomUUID()).cart(cart).product(product).quantity(1).build();
        activeItem1.setIsActive(true);

        when(cardItemDetailRepository.findByCart_UserAndIsActiveTrue(user)).thenReturn(List.of(activeItem1));

        addToCardService.clearActiveCartItems(user);

        assertThat(activeItem1.getIsActive()).isFalse();
        verify(cardItemDetailRepository).saveAll(List.of(activeItem1));
    }
}
