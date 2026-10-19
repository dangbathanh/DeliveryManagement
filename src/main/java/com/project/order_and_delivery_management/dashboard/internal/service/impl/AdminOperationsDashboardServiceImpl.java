package com.project.order_and_delivery_management.dashboard.internal.service.impl;

import com.project.order_and_delivery_management.assignment.api.dto.response.AssignmentOperationalStatisticsResponse;
import com.project.order_and_delivery_management.assignment.api.dto.response.AssignmentPeriodStatisticsResponse;
import com.project.order_and_delivery_management.assignment.api.service.AssignmentOperationalStatisticsService;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.dashboard.api.dto.response.AdminDetailedStatisticsResponse;
import com.project.order_and_delivery_management.dashboard.api.dto.response.AdminOperationsDashboardResponse;
import com.project.order_and_delivery_management.dashboard.api.dto.response.AssignmentDashboardStatisticsResponse;
import com.project.order_and_delivery_management.dashboard.api.dto.response.AssignmentPeriodDashboardStatisticsResponse;
import com.project.order_and_delivery_management.dashboard.api.dto.response.MatchingDashboardStatisticsResponse;
import com.project.order_and_delivery_management.dashboard.api.dto.response.MatchingPeriodDashboardStatisticsResponse;
import com.project.order_and_delivery_management.dashboard.api.dto.response.OrderDashboardStatisticsResponse;
import com.project.order_and_delivery_management.dashboard.api.dto.response.OrderPeriodDashboardStatisticsResponse;
import com.project.order_and_delivery_management.dashboard.api.dto.response.ShipperDashboardStatisticsResponse;
import com.project.order_and_delivery_management.dashboard.api.dto.response.ShipperPeriodDashboardStatisticsResponse;
import com.project.order_and_delivery_management.dashboard.api.service.AdminOperationsDashboardService;
import com.project.order_and_delivery_management.order.api.dto.response.OrderOperationalStatisticsResponse;
import com.project.order_and_delivery_management.order.api.dto.response.OrderPeriodStatisticsResponse;
import com.project.order_and_delivery_management.order.api.service.OrderOperationalStatisticsService;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperOperationalStatisticsResponse;
import com.project.order_and_delivery_management.user.api.service.ShipperOperationalStatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class AdminOperationsDashboardServiceImpl
        implements AdminOperationsDashboardService {

    private final OrderOperationalStatisticsService orderStatisticsService;
    private final AssignmentOperationalStatisticsService assignmentStatisticsService;
    private final ShipperOperationalStatisticsService shipperStatisticsService;

    @Override
    @Transactional(readOnly = true)
    public AdminOperationsDashboardResponse getDashboard() {
        Instant generatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        OrderOperationalStatisticsResponse orders =
                orderStatisticsService.getStatistics();
        AssignmentOperationalStatisticsResponse assignments =
                assignmentStatisticsService.getStatistics();
        ShipperOperationalStatisticsResponse shippers =
                shipperStatisticsService.getStatistics();

        return new AdminOperationsDashboardResponse(
                generatedAt,
                toOrderStatistics(orders),
                new MatchingDashboardStatisticsResponse(
                        assignments.offeringMatchings(),
                        assignments.exhaustedMatchings()
                ),
                new AssignmentDashboardStatisticsResponse(
                        assignments.active(),
                        assignments.completed(),
                        assignments.cancelled()
                ),
                new ShipperDashboardStatisticsResponse(
                        shippers.activeAccounts(),
                        shippers.online(),
                        shippers.offline(),
                        assignments.active()
                )
        );
    }

    @Override
    @Transactional(readOnly = true)
    public AdminDetailedStatisticsResponse getDetailedStatistics(
            Instant from,
            Instant to
    ) {
        validatePeriod(from, to);

        Instant generatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        OrderPeriodStatisticsResponse orders =
                orderStatisticsService.getPeriodStatistics(from, to);
        AssignmentPeriodStatisticsResponse assignments =
                assignmentStatisticsService.getPeriodStatistics(from, to);
        AssignmentOperationalStatisticsResponse currentAssignments =
                assignmentStatisticsService.getStatistics();
        ShipperOperationalStatisticsResponse shippers =
                shipperStatisticsService.getStatistics();

        long deliveryOutcomes = Math.addExact(
                orders.delivered(),
                orders.returned()
        );
        long resolvedMatchings = Math.addExact(
                assignments.matchingsAssigned(),
                assignments.matchingsExhausted()
        );

        return new AdminDetailedStatisticsResponse(
                generatedAt,
                from,
                to,
                new OrderPeriodDashboardStatisticsResponse(
                        orders.created(),
                        orders.delivered(),
                        orders.returned(),
                        orders.cancelled(),
                        deliveryOutcomes,
                        percentage(orders.delivered(), deliveryOutcomes),
                        percentage(orders.returned(), deliveryOutcomes)
                ),
                new MatchingPeriodDashboardStatisticsResponse(
                        assignments.matchingsAssigned(),
                        assignments.matchingsExhausted(),
                        resolvedMatchings,
                        percentage(
                                assignments.matchingsAssigned(),
                                resolvedMatchings
                        ),
                        assignments.averageMatchingSeconds()
                ),
                new AssignmentPeriodDashboardStatisticsResponse(
                        assignments.assignmentsCreated(),
                        assignments.assignmentsCompleted(),
                        assignments.assignmentsCancelled(),
                        assignments.averagePickupWaitSeconds(),
                        assignments.averageDeliverySeconds(),
                        assignments.averageReturnSeconds()
                ),
                new ShipperPeriodDashboardStatisticsResponse(
                        shippers.activeAccounts(),
                        shippers.online(),
                        shippers.offline(),
                        currentAssignments.active(),
                        assignments.distinctAssignedShippers(),
                        assignments.distinctCompletedShippers()
                )
        );
    }

    private OrderDashboardStatisticsResponse toOrderStatistics(
            OrderOperationalStatisticsResponse source
    ) {
        return new OrderDashboardStatisticsResponse(
                source.total(),
                source.pendingPayment(),
                source.created(),
                source.assigned(),
                source.pickedUp(),
                source.inDelivery(),
                source.delivered(),
                source.returning(),
                source.returned(),
                source.cancelled()
        );
    }

    private BigDecimal percentage(long part, long total) {
        if (total == 0) {
            return null;
        }

        return BigDecimal.valueOf(part)
                .multiply(BigDecimal.valueOf(100))
                .divide(
                        BigDecimal.valueOf(total),
                        2,
                        RoundingMode.HALF_UP
                );
    }

    private void validatePeriod(Instant from, Instant to) {
        if (from == null || to == null || !to.isAfter(from)) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }
}
