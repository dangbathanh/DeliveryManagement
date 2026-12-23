package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.internal.entity.DeliveryAssignment;
import com.project.delivery.assignment.internal.entity.OrderMatching;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.order.api.dto.response.AssignmentOrderStateSnapshot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AssignmentStateGuardTest {

    private static final Instant STARTED_AT = Instant.parse("2026-12-23T03:00:00Z");

    @Test
    void createdOrder_allowsOfferingOrExhaustedMatching() {
        OrderMatching matching = offeringMatching();
        assertDoesNotThrow(() -> AssignmentStateGuard.requireConsistent(orderIn(OrderStatus.CREATED), matching));

        matching.exhaust(matching.getSearchDeadlineAt());
        assertDoesNotThrow(() -> AssignmentStateGuard.requireConsistent(orderIn(OrderStatus.CREATED), matching));
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = "CREATED", mode = EnumSource.Mode.EXCLUDE)
    void offeringMatching_isRejectedForEveryOtherOrderStatus(OrderStatus status) {
        AssignmentOrderStateSnapshot order = orderIn(status);

        assertThrows(IllegalStateException.class,
                () -> AssignmentStateGuard.requireConsistent(order, offeringMatching()));
    }

    @Test
    void assignedOrder_requiresActiveAssignment() {
        OrderMatching matching = offeringMatching();
        matching.assign(STARTED_AT.plusSeconds(10));
        AssignmentOrderStateSnapshot order = orderIn(OrderStatus.ASSIGNED);

        assertDoesNotThrow(() -> AssignmentStateGuard.requireConsistent(order, matching, activeAssignment()));
        assertThrows(IllegalStateException.class,
                () -> AssignmentStateGuard.requireConsistent(order, matching, null));
    }

    @Test
    void createdOrder_mustNotHaveActiveAssignment() {
        AssignmentOrderStateSnapshot order = orderIn(OrderStatus.CREATED);

        assertThrows(IllegalStateException.class,
                () -> AssignmentStateGuard.requireConsistent(order, offeringMatching(), activeAssignment()));
    }

    private static AssignmentOrderStateSnapshot orderIn(OrderStatus status) {
        AssignmentOrderStateSnapshot order = mock();
        when(order.status()).thenReturn(status);
        return order;
    }

    private static OrderMatching offeringMatching() {
        return OrderMatching.start(1L, STARTED_AT, STARTED_AT.plusSeconds(1_800));
    }

    private static DeliveryAssignment activeAssignment() {
        return DeliveryAssignment.createManually(1L, 2L, STARTED_AT);
    }
}
