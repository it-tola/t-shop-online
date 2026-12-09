package com.it_tola.tola_store.Repository;

import com.it_tola.tola_store.common.entity.OrderItemDetail;
import com.it_tola.tola_store.dto.BestSellingProductDto;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

public interface OrderItemDetailRepositoryCustom {

    List<BestSellingProductDto> findBestSellingProducts(
            Specification<OrderItemDetail> spec,
            int limit
    );
}
