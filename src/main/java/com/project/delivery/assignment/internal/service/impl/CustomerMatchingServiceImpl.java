package com.project.delivery.assignment.internal.service.impl;

import com.project.delivery.assignment.api.dto.response.OrderMatchingView;
import com.project.delivery.assignment.api.service.CustomerMatchingService;
import com.project.delivery.assignment.internal.entity.DeliveryAssignment;
import com.project.delivery.assignment.internal.entity.OrderMatching;
import com.project.delivery.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.delivery.assignment.internal.repository.OrderMatchingRepository;
import com.project.delivery.assignment.internal.service.CustomerMatchingRetryTransactionalService;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.core.constant.OrderMatchingDisplayState;
import com.project.delivery.core.constant.OrderMatchingStatus;
import com.project.delivery.shipper.api.dto.response.ShipperPublicSummary;
import com.project.delivery.shipper.api.service.ShipperPublicQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CustomerMatchingServiceImpl
        implements CustomerMatchingService {

    private final CustomerMatchingRetryTransactionalService
            retryTransactionalService;
    private final OrderMatchingRepository matchingRepository;
    private final DeliveryAssignmentRepository assignmentRepository;
    private final ShipperPublicQueryService shipperPublicQueryService;

    @Override
    public void retry(Long orderId, Long customerId) {
        retryTransactionalService.retry(orderId, customerId);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, OrderMatchingView> getMatchingViews(
            Set<Long> orderIds
    ) {
        validateOrderIds(orderIds);

        if (orderIds.isEmpty()) {
            return Map.of();
        }

        List<OrderMatching> matchings =
                matchingRepository.findByOrderIdIn(orderIds);

        Set<Long> assignedOrderIds = matchings.stream()
                .filter(matching -> matching.getStatus()
                        == OrderMatchingStatus.ASSIGNED)
                .map(OrderMatching::getOrderId)
                .collect(Collectors.toUnmodifiableSet());

        Map<Long, DeliveryAssignment> assignmentsByOrderId =
                findCurrentOrCompletedAssignments(assignedOrderIds);

        Set<Long> shipperIds = assignmentsByOrderId.values()
                .stream()
                .map(DeliveryAssignment::getShipperId)
                .collect(Collectors.toUnmodifiableSet());

        Map<Long, ShipperPublicSummary> shippersById =
                shipperPublicQueryService.getPublicSummaries(
                        shipperIds
                );

        Map<Long, OrderMatchingView> views = new HashMap<>();

        for (OrderMatching matching : matchings) {
            switch (matching.getStatus()) {
                case OFFERING -> views.put(
                        matching.getOrderId(),
                        new OrderMatchingView(
                                matching.getOrderId(),
                                OrderMatchingDisplayState.SEARCHING,
                                null,
                                null
                        )
                );

                case EXHAUSTED -> views.put(
                        matching.getOrderId(),
                        new OrderMatchingView(
                                matching.getOrderId(),
                                OrderMatchingDisplayState
                                        .NO_SHIPPER_AVAILABLE,
                                null,
                                null
                        )
                );

                case ASSIGNED -> views.put(
                        matching.getOrderId(),
                        createAssignedView(
                                matching,
                                assignmentsByOrderId,
                                shippersById
                        )
                );

                case CANCELLED -> {
                    // Order đã bị hủy nên không có Matching view.
                }
            }
        }

        return Map.copyOf(views);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, OrderMatchingDisplayState> getMatchingStates(Set<Long> orderIds) {
        validateOrderIds(orderIds);

        if (orderIds.isEmpty()) {
            return Map.of();
        }

        return matchingRepository.findByOrderIdIn(orderIds)
                .stream()
                .filter(matching -> matching.getStatus() != OrderMatchingStatus.CANCELLED)
                .collect(Collectors.toUnmodifiableMap(
                        OrderMatching::getOrderId,
                        matching -> toDisplayState(matching.getStatus())
                ));
    }

    private OrderMatchingDisplayState toDisplayState(OrderMatchingStatus status) {
        return switch (status) {
            case OFFERING -> OrderMatchingDisplayState.SEARCHING;
            case EXHAUSTED -> OrderMatchingDisplayState.NO_SHIPPER_AVAILABLE;
            case ASSIGNED -> OrderMatchingDisplayState.ASSIGNED;
            case CANCELLED -> throw new IllegalArgumentException(
                    "Cancelled Matching has no display state"
            );
        };
    }

    private Map<Long, DeliveryAssignment>
    findCurrentOrCompletedAssignments(
            Collection<Long> orderIds
    ) {
        if (orderIds.isEmpty()) {
            return Map.of();
        }

        return assignmentRepository
                .findByOrderIdInAndStatusIn(
                        orderIds,
                        Set.of(
                                DeliveryAssignmentStatus.ACTIVE,
                                DeliveryAssignmentStatus.COMPLETED
                        )
                )
                .stream()
                .collect(Collectors.toUnmodifiableMap(
                        DeliveryAssignment::getOrderId,
                        Function.identity()
                ));
    }

    private OrderMatchingView createAssignedView(
            OrderMatching matching,
            Map<Long, DeliveryAssignment> assignmentsByOrderId,
            Map<Long, ShipperPublicSummary> shippersById
    ) {
        DeliveryAssignment assignment =
                assignmentsByOrderId.get(matching.getOrderId());

        if (assignment == null) {
            throw new IllegalStateException(
                    "ASSIGNED Matching has no current or completed Assignment"
            );
        }

        ShipperPublicSummary shipper =
                shippersById.get(assignment.getShipperId());

        if (shipper == null) {
            throw new IllegalStateException(
                    "Assignment has no Shipper public summary"
            );
        }

        return new OrderMatchingView(
                matching.getOrderId(),
                OrderMatchingDisplayState.ASSIGNED,
                assignment.getId(),
                shipper
        );
    }

    private void validateOrderIds(Set<Long> orderIds) {
        if (orderIds == null) {
            throw new IllegalArgumentException(
                    "Order IDs must not be null"
            );
        }

        if (orderIds.stream().anyMatch(
                orderId -> orderId == null || orderId <= 0
        )) {
            throw new IllegalArgumentException(
                    "Order IDs must be greater than zero"
            );
        }
    }
}