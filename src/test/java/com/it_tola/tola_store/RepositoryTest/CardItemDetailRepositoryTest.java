package com.it_tola.tola_store.RepositoryTest;


import com.it_tola.tola_store.Repository.CardItemDetailRepository;
import com.it_tola.tola_store.common.entity.Cart;
import com.it_tola.tola_store.common.entity.CartItem;
import com.it_tola.tola_store.common.entity.Product;
import com.it_tola.tola_store.common.entity.User;
import com.it_tola.tola_store.config.CacheTestConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit / slice tests for {@link CardItemDetailRepository}.
 *
 * @DataJpaTest spins up an in-memory (H2) database, configures Spring Data
 * JPA repositories, and wraps each test in a transaction that is rolled
 * back afterwards, so tests stay isolated from each other.
 * <p>
 * NOTE: Field/setter names for Cart, CartItem, Product and User are assumed
 * based on common naming conventions (id, user, product, cart, quantity,
 * name, price). Adjust them to match your actual entity classes if they
 * differ.
 */
@DataJpaTest
@Import(CacheTestConfig.class)
@ActiveProfiles("test") // expects an application-test.properties/yml with H2 config, or falls back to Spring Boot's auto H2 config if h2 is on the test classpath
class CardItemDetailRepositoryTest {

    @Autowired
    private CardItemDetailRepository cardItemDetailRepository;

    @Autowired
    private jakarta.persistence.EntityManager entityManager;

    private User user;
    private Cart cart;
    private Product product;
    private CartItem cartItem;

    @BeforeEach
    void setUp() {
        // ---- User ----
        user = new User();
        // If User uses UUID id generation strategy, leave id null and let JPA assign it.
        user.setEmail("test-user@example.com");
        user.setFirstName("Jane");
        user.setStatus(com.it_tola.tola_store.common.enums.UserStatus.ACTIVE);
        entityManager.persist(user);

        // ---- Cart ----
        cart = new Cart();
        cart.setUser(user);
        entityManager.persist(cart);

        // ---- Product ----
        product = new Product();
        product.setName("Hydrating Serum");
        product.setSalePrice(BigDecimal.valueOf(19.99));
        entityManager.persist(product);

        // ---- CartItem ----
        cartItem = new CartItem();
        cartItem.setCart(cart);
        cartItem.setProduct(product);
        cartItem.setQuantity(2);
        cartItem.setIsActive(true);
        entityManager.persist(cartItem);

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    @DisplayName("findByCartAndProduct returns the matching CartItem when it exists")
    void findByCartAndProduct_whenExists_returnsCartItem() {
        Optional<CartItem> result = cardItemDetailRepository.findByCartAndProduct(cart, product);

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(cartItem.getId());
        assertThat(result.get().getQuantity()).isEqualTo(2);
    }

    @Test
    @DisplayName("findByCartAndProduct returns empty when no CartItem matches")
    void findByCartAndProduct_whenNotExists_returnsEmpty() {
        Product otherProduct = new Product();
        otherProduct.setName("Vitamin C Toner");
        otherProduct.setSalePrice(BigDecimal.valueOf(14.50));
        entityManager.persist(otherProduct);
        entityManager.flush();

        Optional<CartItem> result = cardItemDetailRepository.findByCartAndProduct(cart, otherProduct);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("findByCart_User_Id returns all cart items belonging to the user's cart")
    void findByCartUserId_returnsCartItems() {
        List<CartItem> results = cardItemDetailRepository.findByCart_User_Id(user.getId());

        assertThat(results).hasSize(1);
        assertThat(results.getFirst().getCart().getId()).isEqualTo(cart.getId());
        assertThat(results.getFirst().getProduct().getId()).isEqualTo(product.getId());
    }

    @Test
    @DisplayName("findByCart_User_Id returns empty list for a user with no cart items")
    void findByCartUserId_whenNoItems_returnsEmptyList() {
        UUID randomUserId = UUID.randomUUID();

        List<CartItem> results = cardItemDetailRepository.findByCart_User_Id(randomUserId);

        assertThat(results).isEmpty();
    }

    @Test
    @DisplayName("findByCart_User_IdAndIsActiveTrue returns active items and ignores inactive items")
    void findByCart_User_IdAndIsActiveTrue_returnsOnlyActiveItems() {
        // Create an inactive cart item for another product in the same cart
        Product inactiveProduct = new Product();
        inactiveProduct.setName("Cleanser");
        inactiveProduct.setSalePrice(BigDecimal.valueOf(10.00));
        entityManager.persist(inactiveProduct);

        CartItem inactiveItem = new CartItem();
        inactiveItem.setCart(cart);
        inactiveItem.setProduct(inactiveProduct);
        inactiveItem.setQuantity(1);
        inactiveItem.setIsActive(false); // e.g. paid and cleared
        entityManager.persist(inactiveItem);
        entityManager.flush();
        entityManager.clear();

        List<CartItem> activeItems = cardItemDetailRepository.findByCart_User_IdAndIsActiveTrue(user.getId());

        assertThat(activeItems).hasSize(1);
        assertThat(activeItems.getFirst().getProduct().getId()).isEqualTo(product.getId());
        assertThat(activeItems.getFirst().getIsActive()).isTrue();
    }

    @Test
    @DisplayName("findByCart_User_IdAndIsActiveTrue returns empty when all cart items are inactive")
    void findByCart_User_IdAndIsActiveTrue_whenAllInactive_returnsEmpty() {
        CartItem item = entityManager.find(CartItem.class, cartItem.getId());
        item.setIsActive(false);
        entityManager.persist(item);
        entityManager.flush();
        entityManager.clear();

        List<CartItem> results = cardItemDetailRepository.findByCart_User_IdAndIsActiveTrue(user.getId());

        assertThat(results).isEmpty();
    }
}