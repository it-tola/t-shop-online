package com.it_tola.tola_store.Repository;

import com.it_tola.tola_store.common.entity.Cart;
import com.it_tola.tola_store.common.entity.CartItem;
import com.it_tola.tola_store.common.entity.Product;
import com.it_tola.tola_store.common.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CardItemDetailRepository extends JpaRepository<CartItem, UUID> {

    Optional<CartItem> findByCartAndProduct(Cart cart, Product product);

    @EntityGraph(attributePaths = {"cart", "product"})
    List<CartItem> findByCart_User_Id(UUID userId);

    @EntityGraph(attributePaths = {"cart", "cart.user", "product"})
    List<CartItem> findByCart_User_IdAndIsActiveTrue(UUID userId);

    Optional<CartItem> findByCartAndProductAndIsActiveTrue(Cart cart, Product product);

    List<CartItem> findByCart_UserAndIsActiveTrue(User user);
}

