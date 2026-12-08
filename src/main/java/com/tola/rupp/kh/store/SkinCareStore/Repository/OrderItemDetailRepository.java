package com.tola.rupp.kh.store.SkinCareStore.Repository;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.OrderItemDetail;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.OrderItemId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface OrderItemDetailRepository extends JpaRepository<OrderItemDetail, OrderItemId> ,OrderItemDetailRepositoryCustom{
    List<OrderItemDetail> findByIdOrderId(UUID orderId);
}