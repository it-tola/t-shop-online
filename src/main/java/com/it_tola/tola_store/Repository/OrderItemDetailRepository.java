package com.it_tola.tola_store.Repository;

import com.it_tola.tola_store.common.entity.OrderItemDetail;
import com.it_tola.tola_store.common.entity.OrderItemId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface OrderItemDetailRepository extends JpaRepository<OrderItemDetail, OrderItemId> ,OrderItemDetailRepositoryCustom{
    List<OrderItemDetail> findByIdOrderId(UUID orderId);
}