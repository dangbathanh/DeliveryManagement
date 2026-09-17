package com.project.order_and_delivery_management.order.internal.repository;

import com.project.order_and_delivery_management.order.internal.entity.Order;
import com.project.order_and_delivery_management.order.internal.model.AdminOrderQueryCriteria;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class AdminOrderSpecifications {

    private AdminOrderSpecifications() {
    }

    public static Specification<Order> from(
            AdminOrderQueryCriteria criteria
    ) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (criteria.status() != null) {
                predicates.add(builder.equal(
                        root.get("status"),
                        criteria.status()
                ));
            }

            if (criteria.orderCode() != null) {
                predicates.add(builder.equal(
                        root.get("orderCode"),
                        criteria.orderCode()
                ));
            }

            if (criteria.customerId() != null) {
                predicates.add(builder.equal(
                        root.get("customerId"),
                        criteria.customerId()
                ));
            }

            if (criteria.receiverCustomerId() != null) {
                predicates.add(builder.equal(
                        root.get("receiverCustomerId"),
                        criteria.receiverCustomerId()
                ));
            }

            if (criteria.createdFrom() != null) {
                predicates.add(builder.greaterThanOrEqualTo(
                        root.<Instant>get("createdAt"),
                        criteria.createdFrom()
                ));
            }

            if (criteria.createdTo() != null) {
                predicates.add(builder.lessThan(
                        root.<Instant>get("createdAt"),
                        criteria.createdTo()
                ));
            }

            return builder.and(
                    predicates.toArray(Predicate[]::new)
            );
        };
    }
}