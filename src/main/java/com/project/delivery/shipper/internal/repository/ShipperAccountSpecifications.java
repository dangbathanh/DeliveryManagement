package com.project.delivery.shipper.internal.repository;

import com.project.delivery.core.model.AccountSearchCriteria;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.api.model.ShipperOnlineStatus;
import com.project.delivery.shipper.internal.entity.Shipper;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public final class ShipperAccountSpecifications {

    private ShipperAccountSpecifications() {
    }

    public static Specification<Shipper> from(
            AccountSearchCriteria criteria,
            ShipperAccessStatus status,
            ShipperOnboardingStatus onboardingStatus,
            ShipperOnlineStatus onlineStatus
    ) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status != null) {
                predicates.add(builder.equal(root.get("accessStatus"), status));
            }

            if (onboardingStatus != null) {
                predicates.add(builder.equal(root.get("onboardingStatus"), onboardingStatus));
            }

            if (onlineStatus != null) {
                predicates.add(builder.equal(root.get("onlineStatus"), onlineStatus));
            }

            if (criteria.keyword() != null) {
                predicates.add(builder.or(Stream.of("fullName", "phoneNumber", "email", "licensePlate")
                        .map(field -> builder.like(
                                builder.lower(root.get(field)),
                                criteria.containsPattern(),
                                AccountSearchCriteria.LIKE_ESCAPE
                        ))
                        .toArray(Predicate[]::new)));
            }

            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
