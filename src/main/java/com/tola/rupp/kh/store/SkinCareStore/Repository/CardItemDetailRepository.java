package com.tola.rupp.kh.store.SkinCareStore.Repository;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.Cart;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.CartItem;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Product;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CardItemDetailRepository extends JpaRepository<CartItem, UUID> {

    Optional<CartItem> findByCartAndProduct(Cart cart, Product product);

    @EntityGraph(attributePaths = {"cart", "product"})
    List<CartItem> findByCart_User_Id(UUID userId);

    List<CartItem> findByCart_User_IdAndIsActiveTrue(UUID userId);

    Optional<CartItem> findByCartAndProductAndIsActiveTrue(Cart cart, Product product);

    List<CartItem> findByCart_UserAndIsActiveTrue(User user);

    /**
     * Returns active cart items for a user, excluding any product that has
     * already been paid for in a completed order.
     *
     * <p>This is a defensive query: even if {@code isActive} was never set to
     * {@code false} (e.g. a payment callback was missed), paid products will
     * not appear in the cart view.</p>
     */
    @Query("""
        SELECT ci FROM CartItem ci
        WHERE ci.cart.user.id = :userId
          AND ci.isActive = true
          AND NOT EXISTS (
              SELECT oid FROM OrderItemDetail oid
              WHERE oid.product = ci.product
                AND oid.order.user.id = :userId
                AND EXISTS (
                    SELECT p FROM Payment p
                    WHERE p.order = oid.order
                      AND p.status = com.tola.rupp.kh.store.SkinCareStore.common.enums.PaymentStatus.PAID
                )
          )
    """)
    List<CartItem> findActiveUnpaidCartItems(@Param("userId") UUID userId);
}

