package com.tola.rupp.kh.store.SkinCareStore.Repository;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.OrderItemDetail;
import com.tola.rupp.kh.store.SkinCareStore.dto.BestSellingProductDto;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public class OrderItemDetailRepositoryImpl implements OrderItemDetailRepositoryCustom {

    @PersistenceContext
    private EntityManager em;

    @Override
    public List<BestSellingProductDto> findBestSellingProducts(
            Specification<OrderItemDetail> spec, int limit) {

        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<BestSellingProductDto> cq = cb.createQuery(BestSellingProductDto.class);
        Root<OrderItemDetail> root = cq.from(OrderItemDetail.class);

        Path<UUID> productId = root.get("product").get("id");
        Expression<Long> quantity = cb.sumAsLong(root.<Integer>get("quantity"));
        Expression<BigDecimal> revenue = cb.sum(root.<BigDecimal>get("totalPrice"));
        Expression<Long> orders = cb.countDistinct(root.get("order").get("id"));

        cq.select(cb.construct(BestSellingProductDto.class, productId, quantity, revenue, orders))
                .groupBy(productId)
                .orderBy(cb.desc(quantity), cb.asc(productId));

        if (spec != null) {
            Predicate where = spec.toPredicate(root, cq, cb);
            if (where != null) {
                cq.where(where);
            }
        }

        int maxLimit = limit > 0 ? limit : 10;
        return em.createQuery(cq).setMaxResults(maxLimit).getResultList();
    }
}
