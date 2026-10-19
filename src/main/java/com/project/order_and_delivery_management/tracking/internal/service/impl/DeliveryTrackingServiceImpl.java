package com.project.order_and_delivery_management.tracking.internal.service.impl;

import com.project.order_and_delivery_management.assignment.api.dto.response.DeliveryTrackingAssignmentContext;
import com.project.order_and_delivery_management.assignment.api.service.DeliveryTrackingAssignmentQueryService;
import com.project.order_and_delivery_management.core.constant.*;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.core.model.RedisCompareAndSetResult;
import com.project.order_and_delivery_management.core.service.RedisService;
import com.project.order_and_delivery_management.order.api.dto.response.DeliveryTrackingOrderContext;
import com.project.order_and_delivery_management.order.api.service.OrderDeliveryTrackingAccessService;
import com.project.order_and_delivery_management.tracking.api.dto.request.UpdateDeliveryTrackingLocationRequest;
import com.project.order_and_delivery_management.tracking.api.dto.response.DeliveryTrackingLocationResponse;
import com.project.order_and_delivery_management.tracking.api.dto.response.DeliveryTrackingUpdateResponse;
import com.project.order_and_delivery_management.tracking.api.event.DeliveryTrackingLocationUpdatedEvent;
import com.project.order_and_delivery_management.tracking.api.service.DeliveryTrackingService;
import com.project.order_and_delivery_management.tracking.internal.model.DeliveryTrackingSession;
import com.project.order_and_delivery_management.tracking.internal.model.StoredDeliveryTrackingLocation;
import com.project.order_and_delivery_management.tracking.internal.util.DeliveryTrackingRedisKeyFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class DeliveryTrackingServiceImpl
        implements DeliveryTrackingService {

    private final RedisService redisService;
    private final DeliveryTrackingAssignmentQueryService assignmentQueryService;
    private final OrderDeliveryTrackingAccessService orderAccessService;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public DeliveryTrackingUpdateResponse update(
            Long shipperId,
            Long assignmentId,
            UpdateDeliveryTrackingLocationRequest request
    ) {
        requireId(shipperId, "Shipper ID");
        requireId(assignmentId, "Assignment ID");
        validateRequest(request);

        Instant now = Instant.now();
        validateCapturedAt(request.capturedAt(), now);

        DeliveryTrackingSession session =
                getOrCreateSession(assignmentId, shipperId);

        StoreResult result = storeLatestLocation(
                session,
                request,
                now
        );

        StoredDeliveryTrackingLocation stored = result.location();

        if (result.accepted() && result.published()) {
            eventPublisher.publishEvent(
                    new DeliveryTrackingLocationUpdatedEvent(
                            session.orderId(),
                            session.assignmentId(),
                            session.customerId(),
                            session.receiverCustomerId(),
                            stored.latitude(),
                            stored.longitude(),
                            stored.accuracyMeters(),
                            stored.capturedAt(),
                            stored.receivedAt(),
                            stored.receivedAt().plus(
                                    BaseConstant.DELIVERY_TRACKING_LOCATION_TTL
                            )
                    )
            );
        }

        return new DeliveryTrackingUpdateResponse(
                result.accepted(),
                result.published(),
                toAvailableResponse(stored)
        );
    }

    @Override
    public DeliveryTrackingLocationResponse getForOwner(
            Long customerId,
            Long orderId
    ) {
        DeliveryTrackingOrderContext order =
                orderAccessService.requireOwned(orderId, customerId);

        requireOwnerTrackableStatus(order.status());

        DeliveryTrackingAssignmentContext assignment =
                assignmentQueryService.requireActiveForOrder(orderId);

        return readLocation(order, assignment);
    }

    @Override
    public DeliveryTrackingLocationResponse getForReceiver(
            Long receiverCustomerId,
            Long orderId
    ) {
        DeliveryTrackingOrderContext order =
                orderAccessService.requireReceived(
                        orderId,
                        receiverCustomerId
                );

        requireReceiverTrackableStatus(order.status());

        DeliveryTrackingAssignmentContext assignment =
                assignmentQueryService.requireActiveForOrder(orderId);

        return readLocation(order, assignment);
    }

    private DeliveryTrackingSession getOrCreateSession(
            Long assignmentId,
            Long shipperId
    ) {
        String key = DeliveryTrackingRedisKeyFactory
                .sessionKey(assignmentId);

        Optional<DeliveryTrackingSession> cached =
                redisService.get(
                        key,
                        DeliveryTrackingSession.class
                );

        if (cached.isPresent()) {
            requireSessionShipper(cached.get(), shipperId);
            return cached.get();
        }

        DeliveryTrackingAssignmentContext assignment =
                assignmentQueryService.requireActiveForShipper(
                        assignmentId,
                        shipperId
                );

        DeliveryTrackingOrderContext order =
                orderAccessService.getForAssignment(
                        assignment.orderId()
                );

        requireOwnerTrackableStatus(order.status());

        Long receiverCustomerId =
                order.status() == OrderStatus.RETURNING
                        ? null
                        : order.receiverCustomerId();

        DeliveryTrackingSession session =
                new DeliveryTrackingSession(
                        assignment.assignmentId(),
                        assignment.orderId(),
                        assignment.shipperId(),
                        order.customerId(),
                        receiverCustomerId
                );

        redisService.setIfAbsent(
                key,
                session,
                BaseConstant.DELIVERY_TRACKING_SESSION_TTL
        );

        DeliveryTrackingSession effectiveSession =
                redisService.get(
                        key,
                        DeliveryTrackingSession.class
                ).orElse(session);

        requireSessionShipper(effectiveSession, shipperId);
        return effectiveSession;
    }

    private StoreResult storeLatestLocation(
            DeliveryTrackingSession session,
            UpdateDeliveryTrackingLocationRequest request,
            Instant now
    ) {
        String key = DeliveryTrackingRedisKeyFactory
                .locationKey(session.assignmentId());

        for (int attempt = 0;
             attempt < BaseConstant.DELIVERY_TRACKING_CAS_MAX_ATTEMPTS;
             attempt++) {

            Optional<StoredDeliveryTrackingLocation> currentOptional =
                    redisService.get(
                            key,
                            StoredDeliveryTrackingLocation.class
                    );

            if (currentOptional.isEmpty()) {
                StoredDeliveryTrackingLocation first =
                        createStoredLocation(
                                session,
                                request,
                                now,
                                now
                        );

                if (redisService.setIfAbsent(
                        key,
                        first,
                        BaseConstant.DELIVERY_TRACKING_LOCATION_TTL
                )) {
                    return new StoreResult(
                            true,
                            true,
                            first
                    );
                }

                continue;
            }

            StoredDeliveryTrackingLocation current =
                    currentOptional.get();

            if (!request.capturedAt().isAfter(
                    current.capturedAt()
            )) {
                return new StoreResult(
                        false,
                        false,
                        current
                );
            }

            boolean publish = shouldPublish(
                    current,
                    request,
                    now
            );

            StoredDeliveryTrackingLocation next =
                    createStoredLocation(
                            session,
                            request,
                            now,
                            publish
                                    ? now
                                    : current.lastPublishedAt()
                    );

            RedisCompareAndSetResult result =
                    redisService.compareAndSet(
                            key,
                            current,
                            next,
                            BaseConstant.DELIVERY_TRACKING_LOCATION_TTL
                    );

            if (result == RedisCompareAndSetResult.UPDATED) {
                return new StoreResult(
                        true,
                        publish,
                        next
                );
            }
        }

        throw new BusinessException(ErrorCode.SYSTEM_ERROR);
    }

    private boolean shouldPublish(
            StoredDeliveryTrackingLocation current,
            UpdateDeliveryTrackingLocationRequest request,
            Instant now
    ) {
        if (current.lastPublishedAt() == null) {
            return true;
        }

        Duration elapsed = Duration.between(
                current.lastPublishedAt(),
                now
        );

        if (elapsed.compareTo(
                BaseConstant.DELIVERY_TRACKING_PUBLISH_INTERVAL
        ) >= 0) {
            return true;
        }

        return distanceMeters(
                current.latitude().doubleValue(),
                current.longitude().doubleValue(),
                request.latitude().doubleValue(),
                request.longitude().doubleValue()
        ) >= BaseConstant
                .DELIVERY_TRACKING_MIN_PUBLISH_DISTANCE_METERS;
    }

    private DeliveryTrackingLocationResponse readLocation(
            DeliveryTrackingOrderContext order,
            DeliveryTrackingAssignmentContext assignment
    ) {
        Optional<StoredDeliveryTrackingLocation> location =
                redisService.get(
                        DeliveryTrackingRedisKeyFactory.locationKey(
                                assignment.assignmentId()
                        ),
                        StoredDeliveryTrackingLocation.class
                );

        if (location.isEmpty()) {
            return unavailable(
                    order.orderId(),
                    assignment.assignmentId()
            );
        }

        StoredDeliveryTrackingLocation stored = location.get();

        boolean matches =
                stored.assignmentId().equals(
                        assignment.assignmentId()
                )
                        && stored.orderId().equals(order.orderId())
                        && stored.shipperId().equals(
                        assignment.shipperId()
                );

        if (!matches) {
            redisService.delete(
                    DeliveryTrackingRedisKeyFactory.locationKey(
                            assignment.assignmentId()
                    )
            );

            return unavailable(
                    order.orderId(),
                    assignment.assignmentId()
            );
        }

        return toAvailableResponse(stored);
    }

    private StoredDeliveryTrackingLocation createStoredLocation(
            DeliveryTrackingSession session,
            UpdateDeliveryTrackingLocationRequest request,
            Instant receivedAt,
            Instant lastPublishedAt
    ) {
        return new StoredDeliveryTrackingLocation(
                session.assignmentId(),
                session.orderId(),
                session.shipperId(),
                request.latitude(),
                request.longitude(),
                request.accuracyMeters(),
                request.capturedAt(),
                receivedAt,
                lastPublishedAt
        );
    }

    private DeliveryTrackingLocationResponse toAvailableResponse(
            StoredDeliveryTrackingLocation location
    ) {
        return new DeliveryTrackingLocationResponse(
                location.orderId(),
                location.assignmentId(),
                DeliveryTrackingAvailability.AVAILABLE,
                location.latitude(),
                location.longitude(),
                location.accuracyMeters(),
                location.capturedAt(),
                location.receivedAt(),
                location.receivedAt().plus(
                        BaseConstant.DELIVERY_TRACKING_LOCATION_TTL
                )
        );
    }

    private DeliveryTrackingLocationResponse unavailable(
            Long orderId,
            Long assignmentId
    ) {
        return new DeliveryTrackingLocationResponse(
                orderId,
                assignmentId,
                DeliveryTrackingAvailability.UNAVAILABLE,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }

    private void requireOwnerTrackableStatus(OrderStatus status) {
        boolean allowed = switch (status) {
            case ASSIGNED, PICKED_UP, IN_DELIVERY, RETURNING -> true;
            default -> false;
        };

        if (!allowed) {
            throw trackingNotAvailable();
        }
    }

    private void requireReceiverTrackableStatus(OrderStatus status) {
        boolean allowed = switch (status) {
            case ASSIGNED, PICKED_UP, IN_DELIVERY -> true;
            default -> false;
        };

        if (!allowed) {
            throw trackingNotAvailable();
        }
    }

    private void validateRequest(
            UpdateDeliveryTrackingLocationRequest request
    ) {
        if (request == null
                || request.latitude() == null
                || request.longitude() == null
                || request.capturedAt() == null) {
            throw invalidLocation();
        }
    }

    private void validateCapturedAt(
            Instant capturedAt,
            Instant now
    ) {
        Instant oldest = now.minus(
                BaseConstant.DELIVERY_TRACKING_MAX_CAPTURE_AGE
        );

        Instant latest = now.plus(
                BaseConstant.DELIVERY_TRACKING_MAX_FUTURE_SKEW
        );

        if (capturedAt.isBefore(oldest)
                || capturedAt.isAfter(latest)) {
            throw invalidLocation();
        }
    }

    private void requireSessionShipper(
            DeliveryTrackingSession session,
            Long shipperId
    ) {
        if (!session.shipperId().equals(shipperId)) {
            throw new BusinessException(
                    HttpStatus.NOT_FOUND,
                    ErrorCode.DELIVERY_ASSIGNMENT_NOT_FOUND
            );
        }
    }

    private void requireId(Long id, String name) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    name + " must be greater than zero"
            );
        }
    }

    private BusinessException trackingNotAvailable() {
        return new BusinessException(
                HttpStatus.CONFLICT,
                ErrorCode.DELIVERY_TRACKING_NOT_AVAILABLE
        );
    }

    private BusinessException invalidLocation() {
        return new BusinessException(
                HttpStatus.BAD_REQUEST,
                ErrorCode.DELIVERY_TRACKING_LOCATION_INVALID
        );
    }

    private double distanceMeters(
            double latitude1,
            double longitude1,
            double latitude2,
            double longitude2
    ) {
        double earthRadiusMeters = 6_371_000.0;

        double latitudeDelta =
                Math.toRadians(latitude2 - latitude1);
        double longitudeDelta =
                Math.toRadians(longitude2 - longitude1);

        double a = Math.sin(latitudeDelta / 2)
                * Math.sin(latitudeDelta / 2)
                + Math.cos(Math.toRadians(latitude1))
                * Math.cos(Math.toRadians(latitude2))
                * Math.sin(longitudeDelta / 2)
                * Math.sin(longitudeDelta / 2);

        return earthRadiusMeters
                * 2
                * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private record StoreResult(
            boolean accepted,
            boolean published,
            StoredDeliveryTrackingLocation location
    ) {
    }
}