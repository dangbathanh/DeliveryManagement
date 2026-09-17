package com.project.order_and_delivery_management.assignment.internal.service;

import com.project.order_and_delivery_management.assignment.api.event.OrderMatchingRetriedEvent;
import com.project.order_and_delivery_management.assignment.internal.config.AssignmentMatchingProperties;
import com.project.order_and_delivery_management.assignment.internal.entity.OrderMatching;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryOfferRepository;
import com.project.order_and_delivery_management.assignment.internal.repository.OrderMatchingRepository;
import com.project.order_and_delivery_management.core.constant.DeliveryOfferStatus;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.OrderMatchingStatus;
import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.order_and_delivery_management.order.api.service.OrderAssignmentService;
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
    private final DeliveryOfferRepository offerRepository;
    private final AssignmentMatchingProperties properties;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public void retry(
            Long orderId,
            Long customerId
    ) {
        validateInput(orderId, customerId);

        /*
         * Thứ tự khóa:
         * Order -> Matching -> pending Offer.
         */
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
                .findByOrderIdForUpdate(orderId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.ORDER_MATCHING_NOT_FOUND
                ));

        /*
         * Request gọi lặp sau khi retry đã mở lại Matching.
         */
        if (matching.getStatus()
                == OrderMatchingStatus.OFFERING) {
            return;
        }

        if (matching.getStatus()
                != OrderMatchingStatus.EXHAUSTED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ORDER_MATCHING_RETRY_NOT_ALLOWED
            );
        }

        boolean hasPendingOffer = offerRepository
                .findByMatchingIdAndStatusForUpdate(
                        matching.getId(),
                        DeliveryOfferStatus.PENDING
                )
                .isPresent();

        if (hasPendingOffer) {
            throw new IllegalStateException(
                    "EXHAUSTED Matching still has a pending Offer"
            );
        }

        Instant retriedAt = Instant.now();

        boolean retried = matching.retry(
                retriedAt,
                retriedAt.plus(properties.getSearchWindow())
        );

        if (!retried) {
            throw new IllegalStateException(
                    "EXHAUSTED Matching was not retried"
            );
        }

        eventPublisher.publishEvent(
                new OrderMatchingRetriedEvent(
                        matching.getId(),
                        matching.getOrderId(),
                        order.orderCode(),
                        order.customerId(),
                        order.receiverCustomerId(),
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