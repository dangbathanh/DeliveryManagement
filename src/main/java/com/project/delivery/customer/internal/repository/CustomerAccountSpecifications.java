package com.project.delivery.customer.internal.repository;

import com.project.delivery.core.constant.AccountStatus;
import com.project.delivery.core.model.AccountSearchCriteria;
import com.project.delivery.customer.internal.entity.Customer;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public final class CustomerAccountSpecifications {

    private CustomerAccountSpecifications() {
    }

    public static Specification<Customer> from(AccountSearchCriteria criteria, AccountStatus status) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status != null) {
                predicates.add(builder.equal(root.get("accountStatus"), status));
            }

            if (criteria.keyword() != null) {
                predicates.add(builder.or(Stream.of("username", "phoneNumber", "email")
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
