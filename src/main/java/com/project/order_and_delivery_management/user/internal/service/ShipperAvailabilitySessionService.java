package com.project.order_and_delivery_management.user.internal.service;

import com.project.order_and_delivery_management.core.constant.ShipperAvailabilitySessionEndReason;
import com.project.order_and_delivery_management.core.constant.ShipperOnlineStatus;
import com.project.order_and_delivery_management.user.internal.entity.ShipperAvailabilitySession;
import com.project.order_and_delivery_management.user.internal.repository.ShipperAvailabilitySessionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShipperAvailabilitySessionService {

    private final ShipperAvailabilitySessionRepository sessionRepository;

    /**
     * Caller phải:
     * - Có transaction hiện tại.
     * - Đã khóa row Shipper bằng PESSIMISTIC_WRITE.
     * - Chỉ gọi sau khi transition online status hợp lệ.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordTransition(
            Long shipperId,
            ShipperOnlineStatus previousStatus,
            ShipperOnlineStatus currentStatus,
            Instant occurredAt,
            ShipperAvailabilitySessionEndReason endReason
    ) {
        requireInput(
                shipperId,
                previousStatus,
                currentStatus,
                occurredAt
        );

        if (previousStatus == currentStatus) {
            return;
        }

        if (previousStatus == ShipperOnlineStatus.OFFLINE
                && currentStatus == ShipperOnlineStatus.ONLINE) {
            openSession(shipperId, occurredAt, endReason);
            return;
        }

        if (previousStatus == ShipperOnlineStatus.ONLINE
                && currentStatus == ShipperOnlineStatus.OFFLINE) {
            closeSession(shipperId, occurredAt, endReason);
            return;
        }

        throw new IllegalStateException(
                "Unsupported Shipper online status transition"
        );
    }

    private void openSession(
            Long shipperId,
            Instant startedAt,
            ShipperAvailabilitySessionEndReason endReason
    ) {
        if (endReason != null) {
            throw new IllegalArgumentException(
                    "Opening an availability session cannot have an end reason"
            );
        }

        if (sessionRepository
                .findOpenByShipperIdForUpdate(shipperId)
                .isPresent()) {
            throw new IllegalStateException(
                    "Shipper already has an open availability session"
            );
        }

        sessionRepository.save(
                ShipperAvailabilitySession.start(
                        shipperId,
                        startedAt
                )
        );
    }

    private void closeSession(
            Long shipperId,
            Instant endedAt,
            ShipperAvailabilitySessionEndReason endReason
    ) {
        if (endReason == null) {
            throw new IllegalArgumentException(
                    "Closing an availability session requires an end reason"
            );
        }

        ShipperAvailabilitySession session =
                sessionRepository
                        .findOpenByShipperIdForUpdate(shipperId)
                        .orElse(null);

        if (session == null) {
            /*
             * Có thể xảy ra đúng một lần với Shipper đã ONLINE trước
             * khi tính năng history được triển khai. Không tạo dữ liệu
             * giả vì không biết startedAt thực tế.
             */
            log.warn(
                    "Open Shipper availability session is missing shipperId={} endedAt={} endReason={}",
                    shipperId,
                    endedAt,
                    endReason
            );
            return;
        }

        session.close(endedAt, endReason);
        sessionRepository.save(session);
    }

    private void requireInput(
            Long shipperId,
            ShipperOnlineStatus previousStatus,
            ShipperOnlineStatus currentStatus,
            Instant occurredAt
    ) {
        if (shipperId == null || shipperId <= 0) {
            throw new IllegalArgumentException(
                    "Shipper ID must be greater than zero"
            );
        }

        if (previousStatus == null || currentStatus == null) {
            throw new IllegalArgumentException(
                    "Shipper online statuses are required"
            );
        }

        if (occurredAt == null) {
            throw new IllegalArgumentException(
                    "Shipper online status transition time is required"
            );
        }
    }
}