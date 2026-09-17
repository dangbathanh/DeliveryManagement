package com.project.order_and_delivery_management.assignment.internal.service;

import com.project.order_and_delivery_management.assignment.internal.config.AssignmentMatchingProperties;
import com.project.order_and_delivery_management.assignment.internal.model.MatchingResult;
import com.project.order_and_delivery_management.assignment.internal.repository.OrderMatchingDueCandidateProjection;
import com.project.order_and_delivery_management.assignment.internal.repository.OrderMatchingRepository;
import com.project.order_and_delivery_management.core.constant.OrderMatchingStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderMatchingBatchService {

    private final OrderMatchingRepository matchingRepository;
    private final OrderMatchingService matchingService;
    private final AssignmentMatchingProperties properties;

    private Instant cursorNextAttemptAt = Instant.EPOCH;
    private Long cursorMatchingId = 0L;

    public synchronized void processDueMatchings() {
        List<OrderMatchingDueCandidateProjection> candidates =
                matchingRepository.findDueCandidatesAfter(
                        OrderMatchingStatus.OFFERING,
                        Instant.now(),
                        cursorNextAttemptAt,
                        cursorMatchingId,
                        PageRequest.of(0, properties.getBatchSize())
                );

        if (candidates.isEmpty()) {
            resetCursor();
            return;
        }

        for (OrderMatchingDueCandidateProjection candidate
                : candidates) {
            processCandidate(candidate);
        }
    }

    private void processCandidate(
            OrderMatchingDueCandidateProjection candidate
    ) {
        try {
            MatchingResult result =
                    matchingService.process(
                            candidate.getMatchingId()
                    );

            logResult(candidate.getMatchingId(), result);
        } catch (RuntimeException exception) {
            log.error(
                    "Order matching processing failed matchingId={}",
                    candidate.getMatchingId(),
                    exception
            );
        } finally {
            cursorNextAttemptAt = candidate.getNextAttemptAt();
            cursorMatchingId = candidate.getMatchingId();
        }
    }

    private void logResult(
            Long matchingId,
            MatchingResult result
    ) {
        if (result == MatchingResult.OFFER_CREATED) {
            log.info(
                    "Order matching Offer created matchingId={}",
                    matchingId
            );
            return;
        }

        if (result == MatchingResult.EXHAUSTED) {
            log.info(
                    "Order matching exhausted matchingId={}",
                    matchingId
            );
            return;
        }

        log.debug(
                "Order matching processed matchingId={} result={}",
                matchingId,
                result
        );
    }

    private void resetCursor() {
        cursorNextAttemptAt = Instant.EPOCH;
        cursorMatchingId = 0L;
    }
}