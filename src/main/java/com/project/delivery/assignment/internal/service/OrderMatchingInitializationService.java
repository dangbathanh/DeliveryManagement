package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.internal.config.AssignmentMatchingProperties;
import com.project.delivery.assignment.internal.entity.OrderMatching;
import com.project.delivery.assignment.internal.repository.OrderMatchingRepository;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.delivery.order.api.service.OrderAssignmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class OrderMatchingInitializationService {

    private final OrderAssignmentService orderService;
    private final OrderMatchingRepository matchingRepository;
    private final AssignmentMatchingProperties properties;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Optional<Long> ensureMatching(Long orderId) {
        AssignmentOrderStateSnapshot order = orderService.lockForAssignmentProcessing(orderId);

        if (order.status() != OrderStatus.CREATED) {
            return Optional.empty();
        }

        OrderMatching matching = matchingRepository.findByOrderId(orderId)
                .orElseGet(() -> createMatching(orderId));

        return Optional.of(matching.getId());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public OrderMatching startForLockedOrder(AssignmentOrderStateSnapshot order) {
        if (order.status() != OrderStatus.CREATED) {
            throw new IllegalStateException("Order in status " + order.status() + " has no Matching");
        }

        return createMatching(order.orderId());
    }

    private OrderMatching createMatching(Long orderId) {
        Instant startedAt = Instant.now();

        return matchingRepository.saveAndFlush(
                OrderMatching.start(orderId, startedAt, startedAt.plus(properties.getSearchWindow()))
        );
    }
}
