package com.it_tola.tola_store.Repository;

import com.it_tola.tola_store.common.entity.Cart;
import com.it_tola.tola_store.common.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CardRepository extends JpaRepository<Cart, UUID>{
    Optional<Cart> findByUser(User user);
}
