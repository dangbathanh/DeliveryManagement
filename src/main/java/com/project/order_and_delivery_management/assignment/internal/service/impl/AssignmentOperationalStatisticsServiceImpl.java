package com.project.order_and_delivery_management.assignment.internal.service.impl;

import com.project.order_and_delivery_management.assignment.api.dto.response.AssignmentOperationalStatisticsResponse;
import com.project.order_and_delivery_management.assignment.api.dto.response.AssignmentPeriodStatisticsResponse;
import com.project.order_and_delivery_management.assignment.api.service.AssignmentOperationalStatisticsService;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryAssignmentStatusCountProjection;
import com.project.order_and_delivery_management.assignment.internal.repository.OrderMatchingRepository;
import com.project.order_and_delivery_management.assignment.internal.repository.OrderMatchingStatusCountProjection;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentStatus;
import com.project.order_and_delivery_management.core.constant.OrderMatchingStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AssignmentOperationalStatisticsServiceImpl
        implements AssignmentOperationalStatisticsService {

    private final DeliveryAssignmentRepository assignmentRepository;
    private final OrderMatchingRepository matchingRepository;

    @Override
    public AssignmentOperationalStatisticsResponse getStatistics() {
        Map<DeliveryAssignmentStatus, Long> assignmentCounts =
                emptyAssignmentCounts();
        Map<OrderMatchingStatus, Long> matchingCounts =
                emptyMatchingCounts();

        for (DeliveryAssignmentStatusCountProjection projection
                : assignmentRepository.countOperationalAssignmentsByStatus()) {
            assignmentCounts.put(
                    projection.getStatus(),
                    projection.getTotal()
            );
        }

        for (OrderMatchingStatusCountProjection projection
                : matchingRepository.countOperationalMatchingsByStatus()) {
            matchingCounts.put(
                    projection.getStatus(),
                    projection.getTotal()
            );
        }

        return new AssignmentOperationalStatisticsResponse(
                assignmentCounts.get(DeliveryAssignmentStatus.ACTIVE),
                assignmentCounts.get(DeliveryAssignmentStatus.COMPLETED),
                assignmentCounts.get(DeliveryAssignmentStatus.CANCELLED),
                matchingCounts.get(OrderMatchingStatus.OFFERING),
                matchingCounts.get(OrderMatchingStatus.EXHAUSTED)
        );
    }

    @Override
    public AssignmentPeriodStatisticsResponse getPeriodStatistics(
            Instant from,
            Instant to
    ) {
        validatePeriod(from, to);

        return new AssignmentPeriodStatisticsResponse(
                assignmentRepository
                        .countByAssignedAtGreaterThanEqualAndAssignedAtLessThan(
                                from,
                                to
                        ),
                assignmentRepository
                        .countByStatusAndEndedAtGreaterThanEqualAndEndedAtLessThan(
                                DeliveryAssignmentStatus.COMPLETED,
                                from,
                                to
                        ),
                assignmentRepository
                        .countByStatusAndEndedAtGreaterThanEqualAndEndedAtLessThan(
                                DeliveryAssignmentStatus.CANCELLED,
                                from,
                                to
                        ),
                roundSeconds(
                        assignmentRepository.averagePickupWaitSeconds(
                                from,
                                to
                        )
                ),
                roundSeconds(
                        assignmentRepository.averageDeliverySeconds(
                                from,
                                to
                        )
                ),
                roundSeconds(
                        assignmentRepository.averageReturnSeconds(
                                from,
                                to
                        )
                ),
                matchingRepository
                        .countByStatusAndAssignedAtGreaterThanEqualAndAssignedAtLessThan(
                                OrderMatchingStatus.ASSIGNED,
                                from,
                                to
                        ),
                matchingRepository
                        .countByStatusAndExhaustedAtGreaterThanEqualAndExhaustedAtLessThan(
                                OrderMatchingStatus.EXHAUSTED,
                                from,
                                to
                        ),
                roundSeconds(
                        matchingRepository.averageSuccessfulMatchingSeconds(
                                from,
                                to
                        )
                ),
                assignmentRepository.countDistinctAssignedShippers(
                        from,
                        to
                ),
                assignmentRepository.countDistinctCompletedShippers(
                        DeliveryAssignmentStatus.COMPLETED,
                        from,
                        to
                )
        );
    }

    private Map<DeliveryAssignmentStatus, Long> emptyAssignmentCounts() {
        Map<DeliveryAssignmentStatus, Long> counts =
                new EnumMap<>(DeliveryAssignmentStatus.class);

        for (DeliveryAssignmentStatus status
                : DeliveryAssignmentStatus.values()) {
            counts.put(status, 0L);
        }

        return counts;
    }

    private Map<OrderMatchingStatus, Long> emptyMatchingCounts() {
        Map<OrderMatchingStatus, Long> counts =
                new EnumMap<>(OrderMatchingStatus.class);

        for (OrderMatchingStatus status : OrderMatchingStatus.values()) {
            counts.put(status, 0L);
        }

        return counts;
    }

    private Long roundSeconds(Double seconds) {
        return seconds == null ? null : Math.round(seconds);
    }

    private void validatePeriod(Instant from, Instant to) {
        if (from == null || to == null || !to.isAfter(from)) {
            throw new IllegalArgumentException(
                    "Statistics period must satisfy from < to"
            );
        }
    }
}
