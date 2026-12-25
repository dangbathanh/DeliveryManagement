package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.api.event.DeliveryOfferCreatedEvent;
import com.project.delivery.assignment.api.event.OrderMatchingExhaustedEvent;
import com.project.delivery.assignment.internal.config.AssignmentMatchingProperties;
import com.project.delivery.assignment.internal.entity.DeliveryOffer;
import com.project.delivery.assignment.internal.entity.OrderMatching;
import com.project.delivery.assignment.internal.model.MatchingAttemptContext;
import com.project.delivery.assignment.internal.model.MatchingResult;
import com.project.delivery.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.delivery.assignment.internal.repository.DeliveryOfferRepository;
import com.project.delivery.assignment.internal.repository.OrderMatchingRepository;
import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.core.constant.DeliveryOfferStatus;
import com.project.delivery.core.constant.OrderMatchingStatus;
import com.project.delivery.location.api.model.NearbyShipperLocation;
import com.project.delivery.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.delivery.order.api.service.OrderAssignmentService;
import com.project.delivery.shipper.api.dto.response.ShipperAssignmentEligibilitySnapshot;
import com.project.delivery.shipper.api.service.ShipperAssignmentEligibilityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderMatchingTransactionalService {

    private final OrderAssignmentService orderService;
    private final ShipperAssignmentEligibilityService shipperEligibilityService;
    private final OrderMatchingRepository matchingRepository;
    private final DeliveryOfferRepository offerRepository;
    private final DeliveryAssignmentRepository assignmentRepository;
    private final AssignmentMatchingProperties properties;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public Optional<MatchingAttemptContext> prepare(Long orderId) {
        // [order] Khóa đơn trong DB và lấy trạng thái mới nhất
        AssignmentOrderStateSnapshot order = orderService.lockForAssignmentProcessing(orderId);
        // Đọc Matching của đơn
        OrderMatching matching = loadMatching(orderId);
        Instant now = Instant.now();

        // Matching không còn OFFERING hoặc chưa tới giờ tìm thì dừng
        if (!matching.isDueAt(now)) {
            return Optional.empty();
        }

        // Kiểm tra trạng thái đơn và Matching khớp nhau
        AssignmentStateGuard.requireConsistent(order, matching);

        // Tìm Offer đang chờ Shipper trả lời
        Optional<DeliveryOffer> pendingOffer =
                offerRepository.findByOrderIdAndStatus(orderId, DeliveryOfferStatus.PENDING);

        if (pendingOffer.isPresent()) {
            DeliveryOffer offer = pendingOffer.get();

            // Offer còn hạn thì chờ tiếp, hẹn quay lại lúc hết hạn
            if (!offer.isExpiredAt(now)) {
                matching.scheduleNext(offer.getExpiresAt());
                return Optional.empty();
            }

            // Shipper không trả lời kịp: đóng Offer để tìm người khác
            offer.reject(now);
        }

        // Hết thời gian tìm: đóng Matching và báo cho khách
        if (matching.isDeadlineReachedAt(now)) {
            exhaustAndPublish(matching, order, now);
            return Optional.empty();
        }

        // Trả dữ liệu cần để tìm Shipper ngoài transaction
        return Optional.of(new MatchingAttemptContext(
                matching.getId(),
                orderId,
                order.pickupLatitude(),
                order.pickupLongitude(),
                matching.getSearchStartedAt()
        ));
    }

    @Transactional
    public MatchingResult tryCreateOffer(MatchingAttemptContext attempt, NearbyShipperLocation candidate) {
        // [order] Khóa đơn trước
        AssignmentOrderStateSnapshot order = orderService.lockForAssignmentProcessing(attempt.orderId());
        // [shipper] Khóa Shipper sau, để hai đơn không cùng mời một người
        ShipperAssignmentEligibilitySnapshot shipper =
                shipperEligibilityService.lockForAssignment(candidate.shipperId());
        // Đọc Matching sau khi có đủ khóa
        OrderMatching matching = loadMatching(attempt.orderId());
        Instant now = Instant.now();

        // Kiểm tra lại: đơn không còn cần tìm thì dừng hẳn
        if (!isStillSearching(matching, attempt, now)) {
            return MatchingResult.STOPPED;
        }

        // Kiểm tra trạng thái đơn và Matching khớp nhau
        AssignmentStateGuard.requireConsistent(order, matching);

        // Kiểm tra: Shipper không đủ điều kiện, không đủ hạn mức ứng COD hoặc đang bận thì thử người kế tiếp
        if (!shipper.eligibleForNewAssignment()
                || !shipper.canAdvance(order.expectedCashFlow().expectedAdvanceAmount())
                || isShipperBusy(candidate.shipperId())) {
            return MatchingResult.CANDIDATE_UNAVAILABLE;
        }

        // Lưu Offer chờ Shipper trả lời
        DeliveryOffer offer = offerRepository.saveAndFlush(DeliveryOffer.create(
                matching.getId(),
                order.orderId(),
                candidate.shipperId(),
                toPickupDistanceMeters(candidate.distanceMeters()),
                candidate.locationUpdatedAt(),
                now,
                offerExpiry(matching, now)
        ));

        // Hẹn quay lại kiểm tra lúc Offer hết hạn
        matching.scheduleNext(offer.getExpiresAt());

        log.info(
                "Delivery offer created offerId={} orderId={} shipperId={}",
                offer.getId(),
                offer.getOrderId(),
                offer.getShipperId()
        );

        // Báo cho Shipper có Offer mới
        eventPublisher.publishEvent(new DeliveryOfferCreatedEvent(
                offer.getId(),
                offer.getOrderId(),
                order.orderCode(),
                offer.getShipperId(),
                offer.getDisplayExpiresAt(),
                now
        ));

        return MatchingResult.OFFER_CREATED;
    }

    @Transactional
    public void scheduleRetry(Long orderId) {
        // [order] Khóa đơn trong DB
        orderService.lockForAssignmentProcessing(orderId);
        OrderMatching matching = loadMatching(orderId);

        // Không còn tìm hoặc đang có Offer chờ thì không cần hẹn lại
        if (matching.getStatus() != OrderMatchingStatus.OFFERING || hasPendingOffer(orderId)) {
            return;
        }

        // Hẹn giờ tìm lại, scheduler sẽ chạy
        matching.scheduleNext(Instant.now().plus(properties.getRetryDelay()));
    }

    private boolean isStillSearching(OrderMatching matching, MatchingAttemptContext attempt, Instant now) {
        // Còn OFFERING, cùng đợt tìm, chưa hết hạn và chưa có Offer chờ
        return matching.getStatus() == OrderMatchingStatus.OFFERING
                && matching.getSearchStartedAt().equals(attempt.searchStartedAt())
                && !matching.isDeadlineReachedAt(now)
                && !hasPendingOffer(attempt.orderId());
    }

    private boolean hasPendingOffer(Long orderId) {
        return offerRepository.existsByOrderIdAndStatus(orderId, DeliveryOfferStatus.PENDING);
    }

    private boolean isShipperBusy(Long shipperId) {
        // Đang giao đơn khác hoặc đang có Offer chờ trả lời
        return assignmentRepository.existsByShipperIdAndStatus(shipperId, DeliveryAssignmentStatus.ACTIVE)
                || offerRepository.existsByShipperIdAndStatus(shipperId, DeliveryOfferStatus.PENDING);
    }

    private OrderMatching loadMatching(Long orderId) {
        return matchingRepository.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalStateException("Order " + orderId + " has no Matching"));
    }

    private Instant offerExpiry(OrderMatching matching, Instant offeredAt) {
        // Thời gian trả lời cộng vài giây bù trễ mạng
        Instant expiresAt = offeredAt
                .plus(BaseConstant.DELIVERY_OFFER_TTL)
                .plus(BaseConstant.DELIVERY_OFFER_GRACE_PERIOD);

        // Không vượt quá hạn chót tìm Shipper
        return expiresAt.isBefore(matching.getSearchDeadlineAt()) ? expiresAt : matching.getSearchDeadlineAt();
    }

    private long toPickupDistanceMeters(double distanceMeters) {
        if (!Double.isFinite(distanceMeters) || distanceMeters < 0 || distanceMeters > Long.MAX_VALUE) {
            throw new IllegalArgumentException("Candidate pickup distance is invalid");
        }

        return Math.round(distanceMeters);
    }

    private void exhaustAndPublish(OrderMatching matching, AssignmentOrderStateSnapshot order, Instant exhaustedAt) {
        // Chuyển Matching sang EXHAUSTED
        matching.exhaust(exhaustedAt);

        log.info("Order matching exhausted matchingId={} orderId={}", matching.getId(), matching.getOrderId());

        // Báo cho khách là không tìm được Shipper
        eventPublisher.publishEvent(new OrderMatchingExhaustedEvent(
                matching.getId(),
                matching.getOrderId(),
                order.orderCode(),
                order.customerId(),
                exhaustedAt
        ));
    }
}
