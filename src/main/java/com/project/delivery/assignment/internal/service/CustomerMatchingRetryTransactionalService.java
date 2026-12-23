package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.api.event.OrderMatchingRetriedEvent;
import com.project.delivery.assignment.internal.config.AssignmentMatchingProperties;
import com.project.delivery.assignment.internal.entity.OrderMatching;
import com.project.delivery.assignment.internal.repository.OrderMatchingRepository;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.constant.OrderMatchingStatus;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.delivery.order.api.service.OrderAssignmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class CustomerMatchingRetryTransactionalService {

    private final OrderAssignmentService orderService;
    private final OrderMatchingRepository matchingRepository;
    private final AssignmentMatchingProperties properties;
    private final ApplicationEventPublisher eventPublisher;
    private final OrderMatchingInitializationService matchingInitializationService;

    @Transactional
    public void retry(
            Long orderId,
            Long customerId
    ) {
        validateInput(orderId, customerId);

        AssignmentOrderStateSnapshot order =
                orderService.lockOwnedForMatchingRetry(
                        orderId,
                        customerId
                );

        if (order.status() != OrderStatus.CREATED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ORDER_MATCHING_RETRY_NOT_ALLOWED
            );
        }

        OrderMatching matching = matchingRepository
                .findByOrderId(orderId)
                .orElseGet(() -> matchingInitializationService.startForLockedOrder(order));

        AssignmentStateGuard.requireConsistent(order, matching);

        if (matching.getStatus()
                == OrderMatchingStatus.OFFERING) {
            return;
        }

        Instant retriedAt = Instant.now();

        matching.retry(
                retriedAt,
                retriedAt.plus(properties.getSearchWindow())
        );

        eventPublisher.publishEvent(
                new OrderMatchingRetriedEvent(
                        matching.getId(),
                        matching.getOrderId(),
                        order.orderCode(),
                        order.customerId(),
                        retriedAt
                )
        );
    }

    private void validateInput(
            Long orderId,
            Long customerId
    ) {
        if (orderId == null || orderId <= 0
                || customerId == null || customerId <= 0) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }

}