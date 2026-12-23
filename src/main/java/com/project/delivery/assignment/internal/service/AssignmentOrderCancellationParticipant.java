package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.internal.entity.OrderMatching;
import com.project.delivery.assignment.internal.repository.DeliveryOfferRepository;
import com.project.delivery.assignment.internal.repository.OrderMatchingRepository;
import com.project.delivery.core.constant.DeliveryOfferStatus;
import com.project.delivery.core.constant.OrderMatchingStatus;
import com.project.delivery.order.api.service.OrderCancellationParticipant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AssignmentOrderCancellationParticipant implements OrderCancellationParticipant {

    private final OrderMatchingRepository matchingRepository;
    private final DeliveryOfferRepository offerRepository;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void participateInCancellation(Long orderId, Instant cancelledAt) {
        OrderMatching matching = matchingRepository.findByOrderIdForUpdate(orderId).orElse(null);

        if (matching == null || matching.getStatus() == OrderMatchingStatus.CANCELLED) {
            return;
        }

        matching.cancel(cancelledAt);
        offerRepository.findByMatchingIdAndStatusForUpdate(matching.getId(), DeliveryOfferStatus.PENDING)
                .ifPresent(offer -> offer.cancel(cancelledAt));
    }
}
