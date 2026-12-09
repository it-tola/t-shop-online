package com.it_tola.tola_store.specification;

import com.it_tola.tola_store.common.entity.OrderItemDetail;
import com.it_tola.tola_store.common.enums.OrderStatus;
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
