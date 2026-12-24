package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.internal.config.AssignmentMatchingProperties;
import com.project.delivery.assignment.internal.model.MatchingAttemptContext;
import com.project.delivery.assignment.internal.model.MatchingResult;
import com.project.delivery.assignment.internal.repository.DeliveryAssignmentRepository;
import com.project.delivery.assignment.internal.repository.DeliveryOfferRepository;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.location.api.model.NearbyShipperLocation;
import com.project.delivery.location.api.service.NearbyShipperLocationQueryService;
import com.project.delivery.routing.api.model.RoutePoint;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderMatchingService {

    private final NearbyShipperLocationQueryService locationQueryService;
    private final DeliveryOfferRepository offerRepository;
    private final DeliveryAssignmentRepository assignmentRepository;
    private final OrderMatchingTransactionalService transactionalService;
    private final AssignmentMatchingProperties properties;

    public void process(Long orderId) {
        // Kiểm tra đơn còn cần tìm Shipper không, còn thì bắt đầu tìm
        transactionalService.prepare(orderId).ifPresent(this::offerToNearestShipper);
    }

    private void offerToNearestShipper(MatchingAttemptContext attempt) {
        // Duyệt Shipper từ gần đến xa
        for (NearbyShipperLocation candidate : findCandidates(attempt)) {
            // Thử gửi Offer cho người này
            MatchingResult result = transactionalService.tryCreateOffer(attempt, candidate);

            // Đã gửi được hoặc đơn không cần tìm nữa thì dừng
            if (result != MatchingResult.CANDIDATE_UNAVAILABLE) {
                return;
            }
        }

        // Không gửi được cho ai: hẹn giờ tìm lại
        transactionalService.scheduleRetry(attempt.orderId());
    }

    private List<NearbyShipperLocation> findCandidates(MatchingAttemptContext attempt) {
        // [location] Lấy Shipper đang online quanh điểm lấy hàng, gần nhất trước
        List<NearbyShipperLocation> nearby = locationQueryService.findNearby(
                new RoutePoint(attempt.pickupLatitude(), attempt.pickupLongitude()),
                properties.getRadiusKilometers(),
                properties.getCandidateLimit()
        );

        if (nearby.isEmpty()) {
            return List.of();
        }

        // Lấy những người đã được mời hoặc đã hủy đơn này
        Set<Long> tried = findPreviouslyTried(attempt, nearby);

        // Bỏ những người đó, giữ nguyên thứ tự gần đến xa
        return nearby.stream()
                .filter(candidate -> !tried.contains(candidate.shipperId()))
                .toList();
    }

    private Set<Long> findPreviouslyTried(MatchingAttemptContext attempt, List<NearbyShipperLocation> nearby) {
        Set<Long> shipperIds = nearby.stream()
                .map(NearbyShipperLocation::shipperId)
                .collect(Collectors.toUnmodifiableSet());

        // Người đã được mời trong đợt tìm này
        Set<Long> tried = new HashSet<>(offerRepository.findOfferedShipperIdsInWindow(
                attempt.matchingId(),
                shipperIds,
                attempt.searchStartedAt()
        ));
        // Người đã nhận đơn rồi hủy trong đợt tìm này
        tried.addAll(assignmentRepository.findCancelledShipperIdsInWindow(
                attempt.orderId(),
                shipperIds,
                DeliveryAssignmentStatus.CANCELLED,
                attempt.searchStartedAt()
        ));

        return tried;
    }
}
