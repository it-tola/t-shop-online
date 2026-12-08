package com.tola.rupp.kh.store.SkinCareStore.Repository;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.OrderItemDetail;
import com.tola.rupp.kh.store.SkinCareStore.dto.BestSellingProductDto;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

public interface OrderItemDetailRepositoryCustom {

    List<BestSellingProductDto> findBestSellingProducts(
            Specification<OrderItemDetail> spec,
            int limit
    );
}
