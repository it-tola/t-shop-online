package com.tola.rupp.kh.store.SkinCareStore.specification;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.OrderItemDetail;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.OrderStatus;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.Collection;

public final class OrderItemSpecification {

    private OrderItemSpecification() {}

    public static Specification<OrderItemDetail> orderStatusIn(Collection<OrderStatus> statuses) {
        if (statuses == null || statuses.isEmpty()) {
            return (root, query, cb) -> cb.conjunction();
        }
        return (root, query, cb) -> root.get("order").get("orderStatus").in(statuses);
    }

    public static Specification<OrderItemDetail> orderCreatedFrom(LocalDate start) {
        if (start == null) {
            return (root, query, cb) -> cb.conjunction();
        }
        return (root, query, cb) ->
                cb.greaterThanOrEqualTo(root.get("order").<LocalDate>get("createdAt"), start);
    }

    public static Specification<OrderItemDetail> orderCreatedBefore(LocalDate end) {
        if (end == null) {
            return (root, query, cb) -> cb.conjunction();
        }
        return (root, query, cb) ->
                cb.lessThanOrEqualTo(root.get("order").<LocalDate>get("createdAt"), end);
    }
}
