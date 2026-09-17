package com.project.order_and_delivery_management.assignment.internal.service;

import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryOffer;
import com.project.order_and_delivery_management.assignment.internal.entity.OrderMatching;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryOfferRepository;
import com.project.order_and_delivery_management.assignment.internal.repository.OrderMatchingRepository;
import com.project.order_and_delivery_management.core.constant.DeliveryOfferStatus;
import com.project.order_and_delivery_management.core.constant.OrderMatchingStatus;
import com.project.order_and_delivery_management.order.api.service.OrderCancellationParticipant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AssignmentOrderCancellationParticipant
        implements OrderCancellationParticipant {

    private final OrderMatchingRepository matchingRepository;
    private final DeliveryOfferRepository offerRepository;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void participateInCancellation(
            Long orderId,
            Instant cancelledAt
    ) {
        OrderMatching matching = matchingRepository
                .findByOrderIdForUpdate(orderId)
                .orElse(null);

        /*
         * PENDING_PAYMENT chưa có Matching.
         * Cancellation đã xử lý rồi cũng phải idempotent.
         */
        if (matching == null
                || matching.getStatus()
                == OrderMatchingStatus.CANCELLED) {
            return;
        }

        /*
         * Quyền hủy Order ASSIGNED không được mở rộng trong MIG-05.
         * Nếu đến đây với Matching ASSIGNED thì state giữa Order và
         * Assignment đã không nhất quán.
         */
        if (matching.getStatus()
                == OrderMatchingStatus.ASSIGNED) {
            throw new IllegalStateException(
                    "Assigned Order matching cannot be cancelled"
            );
        }

        Optional<DeliveryOffer> pendingOffer =
                offerRepository
                        .findByMatchingIdAndStatusForUpdate(
                                matching.getId(),
                                DeliveryOfferStatus.PENDING
                        );

        pendingOffer.ifPresent(offer -> {
            if (!offer.getOrderId().equals(orderId)) {
                throw new IllegalStateException(
                        "Offer and Matching belong to different Orders"
                );
            }

            if (!offer.cancel(cancelledAt)) {
                throw new IllegalStateException(
                        "Pending Offer was not cancelled"
                );
            }
        });

        boolean cancelled = matching.cancel(cancelledAt);

        if (!cancelled) {
            throw new IllegalStateException(
                    "Order Matching was not cancelled from status "
                            + matching.getStatus()
            );
        }
    }
}