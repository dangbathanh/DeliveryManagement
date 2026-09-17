package com.project.order_and_delivery_management.assignment.internal.repository;

import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryAssignment;
import com.project.order_and_delivery_management.assignment.internal.model.ShipperAssignmentHistoryCriteria;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class ShipperAssignmentHistorySpecifications {

    private static final Set<DeliveryAssignmentStatus> TERMINAL_STATUSES =
            Set.of(
                    DeliveryAssignmentStatus.COMPLETED,
                    DeliveryAssignmentStatus.CANCELLED
            );

    private ShipperAssignmentHistorySpecifications() {
    }

    public static Specification<DeliveryAssignment> from(
            ShipperAssignmentHistoryCriteria criteria
    ) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(builder.equal(
                    root.get("shipperId"),
                    criteria.shipperId()
            ));

            if (criteria.status() == null) {
                predicates.add(
                        root.get("status").in(TERMINAL_STATUSES)
                );
            } else {
                predicates.add(builder.equal(
                        root.get("status"),
                        criteria.status()
                ));
            }

            predicates.add(builder.isNotNull(
                    root.get("endedAt")
            ));

            if (criteria.endedFrom() != null) {
                predicates.add(builder.greaterThanOrEqualTo(
                        root.<Instant>get("endedAt"),
                        criteria.endedFrom()
                ));
            }

            if (criteria.endedTo() != null) {
                predicates.add(builder.lessThan(
                        root.<Instant>get("endedAt"),
                        criteria.endedTo()
                ));
            }

            return builder.and(
                    predicates.toArray(Predicate[]::new)
            );
        };
    }
}