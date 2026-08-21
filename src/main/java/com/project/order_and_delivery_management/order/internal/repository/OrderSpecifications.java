package com.project.order_and_delivery_management.order.internal.repository;

import com.project.order_and_delivery_management.order.internal.entity.Order;
import com.project.order_and_delivery_management.order.internal.model.OrderQueryCriteria;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class OrderSpecifications {

    private static final String CUSTOMER_ID_FIELD = "customerId";
    private static final String RECEIVER_CUSTOMER_ID_FIELD =
            "receiverCustomerId";

    private OrderSpecifications() {
    }

    public static Specification<Order> forOwner(
            Long customerId,
            OrderQueryCriteria criteria
    ) {
        return forViewer(
                CUSTOMER_ID_FIELD,
                customerId,
                criteria
        );
    }

    public static Specification<Order> forReceiver(
            Long receiverCustomerId,
            OrderQueryCriteria criteria
    ) {
        return forViewer(
                RECEIVER_CUSTOMER_ID_FIELD,
                receiverCustomerId,
                criteria
        );
    }

    private static Specification<Order> forViewer(
            String viewerField,
            Long viewerCustomerId,
            OrderQueryCriteria criteria
    ) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(
                    builder.equal(
                            root.get(viewerField),
                            viewerCustomerId
                    )
            );

            if (criteria.status() != null) {
                predicates.add(
                        builder.equal(
                                root.get("status"),
                                criteria.status()
                        )
                );
            }

            if (criteria.orderCode() != null) {
                predicates.add(
                        builder.equal(
                                root.get("orderCode"),
                                criteria.orderCode()
                        )
                );
            }

            if (criteria.createdFrom() != null) {
                predicates.add(
                        builder.greaterThanOrEqualTo(
                                root.<Instant>get("createdAt"),
                                criteria.createdFrom()
                        )
                );
            }

            if (criteria.createdTo() != null) {
                predicates.add(
                        builder.lessThan(
                                root.<Instant>get("createdAt"),
                                criteria.createdTo()
                        )
                );
            }

            return builder.and(
                    predicates.toArray(Predicate[]::new)
            );
        };
    }
}