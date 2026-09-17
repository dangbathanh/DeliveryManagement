package com.project.order_and_delivery_management.assignment.internal.service;

import com.project.order_and_delivery_management.assignment.internal.config.AssignmentMatchingProperties;
import com.project.order_and_delivery_management.assignment.internal.entity.OrderMatching;
import com.project.order_and_delivery_management.assignment.internal.repository.OrderMatchingRepository;
import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.order_and_delivery_management.order.api.service.OrderAssignmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class OrderMatchingInitializationService {

    private final OrderAssignmentService orderService;
    private final OrderMatchingRepository matchingRepository;
    private final AssignmentMatchingProperties properties;

    @Transactional(propagation = Propagation.MANDATORY)
    public void initialize(Long orderId, Instant startedAt) {
        requireInput(orderId, startedAt);

        AssignmentOrderStateSnapshot order =
                orderService.lockForAssignmentProcessing(orderId);

        if (order.status() != OrderStatus.CREATED) {
            return;
        }

        if (matchingRepository
                .findByOrderIdForUpdate(orderId)
                .isPresent()) {
            return;
        }

        OrderMatching matching = OrderMatching.start(
                orderId,
                startedAt,
                startedAt.plus(properties.getSearchWindow())
        );

        matchingRepository.saveAndFlush(matching);
    }

    private void requireInput(Long orderId, Instant startedAt) {
        if (orderId == null || orderId <= 0 || startedAt == null) {
            throw new IllegalArgumentException(
                    "Matching initialization input is invalid"
            );
        }
    }
}