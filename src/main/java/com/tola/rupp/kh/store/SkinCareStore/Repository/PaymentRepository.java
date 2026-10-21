package com.tola.rupp.kh.store.SkinCareStore.Repository;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.Order;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    @Query(value = "SELECT nextval('tlk_sequence')",nativeQuery = true)
    Long getNextVal();

    Optional<Payment> findByBakongMd5(String bakongMd5);

    Optional<Payment> findByOrder(Order order);

    Optional<Payment> findFirstByOrder_IdOrderByCreatedAtDesc(UUID orderId);

    Optional<Payment> findByGatewayTransactionId(String gatewayTransactionId);

    Optional<Payment> findByOrderId(UUID orderId);

    boolean existsByGatewayTransactionId(String gatewayTransactionId);

    Optional<Payment> findByOrder_Id(UUID orderId);

}
