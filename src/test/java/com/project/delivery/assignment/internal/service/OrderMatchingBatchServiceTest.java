package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.internal.config.AssignmentMatchingProperties;
import com.project.delivery.assignment.internal.repository.OrderMatchingDueCandidateProjection;
import com.project.delivery.assignment.internal.repository.OrderMatchingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderMatchingBatchServiceTest {

    private static final Instant DUE_AT = Instant.parse("2026-12-23T03:00:00Z");

    @Mock
    private OrderMatchingRepository matchingRepository;

    @Mock
    private OrderMatchingService matchingService;

    private OrderMatchingBatchService batchService;

    @BeforeEach
    void setUp() {
        AssignmentMatchingProperties properties = new AssignmentMatchingProperties();
        properties.setBatchSize(2);
        batchService = new OrderMatchingBatchService(matchingRepository, matchingService, properties);
    }

    @Test
    void lastPage_restartsScanFromBeginning_soFailedMatchingIsPickedAgain() {
        givenDue(new DueCandidate(1L, 10L, DUE_AT));
        doThrow(new IllegalStateException("Redis unavailable")).when(matchingService).process(10L);

        batchService.processDueMatchings();
        batchService.processDueMatchings();

        verify(matchingRepository, times(2)).findDueCandidatesAfter(any(), any(), eq(Instant.EPOCH), eq(0L), any());
        verify(matchingService, times(2)).process(10L);
    }

    @Test
    void fullPage_continuesAfterLastCandidate() {
        givenDue(new DueCandidate(1L, 10L, DUE_AT), new DueCandidate(2L, 20L, DUE_AT));

        batchService.processDueMatchings();
        batchService.processDueMatchings();

        verify(matchingRepository).findDueCandidatesAfter(any(), any(), eq(Instant.EPOCH), eq(0L), any());
        verify(matchingRepository).findDueCandidatesAfter(any(), any(), eq(DUE_AT), eq(2L), any());
    }

    private void givenDue(OrderMatchingDueCandidateProjection... candidates) {
        when(matchingRepository.findDueCandidatesAfter(any(), any(), any(), anyLong(), any()))
                .thenReturn(List.of(candidates));
    }

    private record DueCandidate(Long matchingId, Long orderId, Instant nextAttemptAt)
            implements OrderMatchingDueCandidateProjection {

        @Override
        public Long getMatchingId() {
            return matchingId;
        }

        @Override
        public Long getOrderId() {
            return orderId;
        }

        @Override
        public Instant getNextAttemptAt() {
            return nextAttemptAt;
        }
    }
}
