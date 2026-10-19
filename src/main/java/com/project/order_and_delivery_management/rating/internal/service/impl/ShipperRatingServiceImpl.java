package com.project.order_and_delivery_management.rating.internal.service.impl;

import com.project.order_and_delivery_management.assignment.api.dto.response.CompletedAssignmentSnapshot;
import com.project.order_and_delivery_management.assignment.api.service.CompletedAssignmentQueryService;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.OrderStatus;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.order.api.dto.response.OrderRatingContext;
import com.project.order_and_delivery_management.order.api.service.OrderRatingContextService;
import com.project.order_and_delivery_management.rating.api.dto.request.CreateShipperRatingRequest;
import com.project.order_and_delivery_management.rating.api.dto.response.ShipperRatingResponse;
import com.project.order_and_delivery_management.rating.api.service.ShipperRatingService;
import com.project.order_and_delivery_management.rating.internal.entity.ShipperRating;
import com.project.order_and_delivery_management.rating.internal.mapper.ShipperRatingMapper;
import com.project.order_and_delivery_management.rating.internal.repository.ShipperRatingRepository;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperRatingStats;
import com.project.order_and_delivery_management.user.api.service.ShipperRatingStatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ShipperRatingServiceImpl
        implements ShipperRatingService {

    private final OrderRatingContextService orderRatingContextService;
    private final CompletedAssignmentQueryService completedAssignmentQueryService;
    private final ShipperRatingStatsService shipperRatingStatsService;
    private final ShipperRatingRepository shipperRatingRepository;
    private final ShipperRatingMapper shipperRatingMapper;

    @Override
    @Transactional
    public ShipperRatingResponse rateShipper(
            Long customerId,
            Long orderId,
            CreateShipperRatingRequest request
    ) {
        validateInput(customerId, orderId, request);

        /*
         * Khóa Order trước để tuần tự hóa hai request đánh giá
         * đồng thời cho cùng một Order.
         */
        OrderRatingContext order =
                orderRatingContextService.lockOwnedOrder(
                        customerId,
                        orderId
                );

        requireTerminalOrder(order);

        CompletedAssignmentSnapshot assignment =
                completedAssignmentQueryService
                        .getCompletedAssignment(order.orderId());

        return shipperRatingRepository
                .findByOrderId(order.orderId())
                .map(existing -> handleReplay(
                        existing,
                        assignment,
                        customerId,
                        request
                ))
                .orElseGet(() -> createRating(
                        order,
                        assignment,
                        customerId,
                        request
                ));
    }

    @Override
    @Transactional(readOnly = true)
    public ShipperRatingResponse getOrderRating(
            Long customerId,
            Long orderId
    ) {
        validateIdentity(customerId, orderId);

        OrderRatingContext order =
                orderRatingContextService.getOwnedOrder(
                        customerId,
                        orderId
                );

        ShipperRating rating = shipperRatingRepository
                .findByOrderId(order.orderId())
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.SHIPPER_RATING_NOT_FOUND
                ));

        requireOwnedRating(rating, order, customerId);

        ShipperRatingStats stats =
                shipperRatingStatsService.getRatingStats(
                        rating.getShipperId()
                );

        return shipperRatingMapper.toResponse(rating, stats);
    }

    private ShipperRatingResponse createRating(
            OrderRatingContext order,
            CompletedAssignmentSnapshot assignment,
            Long customerId,
            CreateShipperRatingRequest request
    ) {
        requireMatchingOrder(order, assignment);

        ShipperRating rating = ShipperRating.create(
                order.orderId(),
                assignment.assignmentId(),
                assignment.shipperId(),
                customerId,
                request.score(),
                request.comment()
        );

        /*
         * Flush để unique constraint của order_id/assignment_id
         * được kiểm tra trước khi tăng thống kê của Shipper.
         * Nếu bước sau lỗi, toàn transaction vẫn rollback.
         */
        shipperRatingRepository.saveAndFlush(rating);

        ShipperRatingStats stats =
                shipperRatingStatsService.recordRating(
                        assignment.shipperId(),
                        request.score()
                );

        return shipperRatingMapper.toResponse(rating, stats);
    }

    private ShipperRatingResponse handleReplay(
            ShipperRating existing,
            CompletedAssignmentSnapshot assignment,
            Long customerId,
            CreateShipperRatingRequest request
    ) {
        requireMatchingAssignment(existing, assignment, customerId);

        if (!Objects.equals(existing.getScore(), request.score())
                || !Objects.equals(
                existing.getComment(),
                request.comment()
        )) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.SHIPPER_RATING_REPLAY_MISMATCH
            );
        }

        ShipperRatingStats stats =
                shipperRatingStatsService.getRatingStats(
                        existing.getShipperId()
                );

        return shipperRatingMapper.toResponse(existing, stats);
    }

    private void requireTerminalOrder(OrderRatingContext order) {
        if (order.status() != OrderStatus.DELIVERED
                && order.status() != OrderStatus.RETURNED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.SHIPPER_RATING_NOT_ALLOWED
            );
        }
    }

    private void requireMatchingOrder(
            OrderRatingContext order,
            CompletedAssignmentSnapshot assignment
    ) {
        if (!Objects.equals(
                order.orderId(),
                assignment.orderId()
        )) {
            throw new IllegalStateException(
                    "Completed Assignment belongs to another Order"
            );
        }
    }

    private void requireMatchingAssignment(
            ShipperRating rating,
            CompletedAssignmentSnapshot assignment,
            Long customerId
    ) {
        boolean matches =
                Objects.equals(
                        rating.getOrderId(),
                        assignment.orderId()
                )
                        && Objects.equals(
                        rating.getAssignmentId(),
                        assignment.assignmentId()
                )
                        && Objects.equals(
                        rating.getShipperId(),
                        assignment.shipperId()
                )
                        && Objects.equals(
                        rating.getRatedByCustomerId(),
                        customerId
                );

        if (!matches) {
            throw new IllegalStateException(
                    "Existing Rating does not match terminal Assignment"
            );
        }
    }

    private void validateInput(
            Long customerId,
            Long orderId,
            CreateShipperRatingRequest request
    ) {
        validateIdentity(customerId, orderId);

        if (request == null || request.score() == null) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }

    private void requireOwnedRating(
            ShipperRating rating,
            OrderRatingContext order,
            Long customerId
    ) {
        if (!Objects.equals(rating.getOrderId(), order.orderId())
                || !Objects.equals(
                rating.getRatedByCustomerId(),
                customerId
        )) {
            throw new IllegalStateException(
                    "Rating ownership does not match Order ownership"
            );
        }
    }

    private void validateIdentity(
            Long customerId,
            Long orderId
    ) {
        if (customerId == null || customerId <= 0
                || orderId == null || orderId <= 0) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }

}