package com.tola.rupp.kh.store.SkinCareStore.Repository;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.Order;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID> {
    @Query(value = "SELECT nextval('tlk_sequence')",nativeQuery = true)
    Long getNextVal();

//    @EntityGraph(attributePaths = {"user", "orderItemDetails", "orderItemDetails.product"})
//    List<Order> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {
            "user",
            "orderItemDetails",
            "orderItemDetails.product",
            "payment",
            "payment.paymentMethod"
    })
    List<Order> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {
            "user",
            "orderItemDetails",
            "orderItemDetails.product",
            "payment",
            "payment.paymentMethod"
    })
    List<Order> findByUser_IdOrderByCreatedAtDesc(UUID userId);

    List<Order> findByUser_Id(UUID userId);

    @EntityGraph(attributePaths = {
            "user",
            "orderItemDetails",
            "orderItemDetails.product"
    })
    Optional<Order> findById(UUID orderId);
}
