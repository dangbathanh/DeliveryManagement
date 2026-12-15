package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.api.dto.response.AssignmentCashEntryResponse;
import com.project.delivery.assignment.api.dto.response.AssignmentCashFlowResponse;
import com.project.delivery.assignment.api.dto.response.ReturnCashObligationResponse;
import com.project.delivery.assignment.internal.entity.AssignmentCashEntry;
import com.project.delivery.assignment.internal.entity.DeliveryAssignment;
import com.project.delivery.assignment.internal.repository.AssignmentCashEntryRepository;
import com.project.delivery.core.constant.AssignmentCashEntryType;
import com.project.delivery.order.api.dto.response.ExpectedOrderCashFlowResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AssignmentCashEntryService {

    private final AssignmentCashEntryRepository entryRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public AssignmentCashFlowResponse recordPickup(
            DeliveryAssignment assignment,
            ExpectedOrderCashFlowResponse expected,
            Instant pickedUpAt
    ) {
        requireExpected(expected);

        record(
                assignment,
                AssignmentCashEntryType.ADVANCE_TO_SENDER,
                expected.expectedAdvanceAmount(),
                pickedUpAt
        );

        record(
                assignment,
                AssignmentCashEntryType.SENDER_FEE,
                expected.expectedSenderCollectionAmount(),
                pickedUpAt
        );

        return getCashFlow(assignment.getId());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public AssignmentCashFlowResponse recordDelivery(
            DeliveryAssignment assignment,
            ExpectedOrderCashFlowResponse expected,
            Instant deliveredAt
    ) {
        requireExpected(expected);

        record(
                assignment,
                AssignmentCashEntryType.RECEIVER_PAYMENT,
                expected.expectedReceiverCollectionAmount(),
                deliveredAt
        );

        return getCashFlow(assignment.getId());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public AssignmentCashFlowResponse recordReturn(
            DeliveryAssignment assignment,
            ReturnCashObligationResponse obligation,
            Instant returnedAt
    ) {
        record(
                assignment,
                AssignmentCashEntryType.RETURN_FROM_SENDER,
                obligation.totalAmount(),
                returnedAt
        );

        return getCashFlow(assignment.getId());
    }

    public ReturnCashObligationResponse calculateReturnObligation(
            ExpectedOrderCashFlowResponse expected,
            Long returnFeeAmount
    ) {
        requireExpected(expected);

        if (returnFeeAmount == null || returnFeeAmount < 0) {
            throw new IllegalStateException(
                    "Order return fee snapshot is invalid"
            );
        }

        long advance = expected.expectedAdvanceAmount();
        long outboundFee = Math.subtractExact(
                expected.expectedReceiverCollectionAmount(),
                advance
        );

        if (outboundFee < 0) {
            throw new IllegalStateException(
                    "Receiver payment cannot be less than the advance"
            );
        }

        long total = Math.addExact(
                Math.addExact(advance, outboundFee),
                returnFeeAmount
        );

        return new ReturnCashObligationResponse(
                advance,
                outboundFee,
                returnFeeAmount,
                total
        );
    }

    @Transactional(readOnly = true)
    public AssignmentCashFlowResponse getCashFlow(Long assignmentId) {
        return getCashFlows(List.of(assignmentId)).get(assignmentId);
    }

    @Transactional(readOnly = true)
    public Map<Long, AssignmentCashFlowResponse> getCashFlows(
            Collection<Long> assignmentIds
    ) {
        Map<Long, List<AssignmentCashEntry>> grouped = new HashMap<>();

        for (Long assignmentId : assignmentIds) {
            grouped.put(assignmentId, new ArrayList<>());
        }

        if (!assignmentIds.isEmpty()) {
            entryRepository
                    .findByAssignmentIdInOrderByRecordedAtAscIdAsc(
                            assignmentIds
                    )
                    .forEach(entry -> grouped
                            .get(entry.getAssignmentId())
                            .add(entry));
        }

        Map<Long, AssignmentCashFlowResponse> result = new HashMap<>();
        grouped.forEach((assignmentId, entries) ->
                result.put(assignmentId, toCashFlow(entries)));
        return result;
    }

    private void record(
            DeliveryAssignment assignment,
            AssignmentCashEntryType type,
            Long amount,
            Instant recordedAt
    ) {
        if (amount == null || amount < 0) {
            throw new IllegalStateException(
                    "Cash entry amount is invalid for " + type
            );
        }

        if (amount == 0) {
            return;
        }

        Optional<AssignmentCashEntry> existing = entryRepository
                .findByAssignmentIdAndEntryType(assignment.getId(), type);

        if (existing.isPresent()) {
            if (existing.get().getAmount() != amount) {
                throw new IllegalStateException(
                        "Recorded cash entry differs for " + type
                );
            }

            return;
        }

        entryRepository.save(AssignmentCashEntry.create(
                assignment,
                type,
                amount,
                recordedAt
        ));
    }

    private AssignmentCashFlowResponse toCashFlow(
            List<AssignmentCashEntry> entries
    ) {
        long cashOut = 0;
        long cashIn = 0;
        List<AssignmentCashEntryResponse> responses = new ArrayList<>();

        for (AssignmentCashEntry entry : entries) {
            if (entry.getEntryType().isCashOut()) {
                cashOut = Math.addExact(cashOut, entry.getAmount());
            } else {
                cashIn = Math.addExact(cashIn, entry.getAmount());
            }

            responses.add(new AssignmentCashEntryResponse(
                    entry.getEntryType(),
                    entry.getAmount(),
                    entry.getRecordedAt()
            ));
        }

        return new AssignmentCashFlowResponse(responses, cashOut, cashIn);
    }

    private void requireExpected(ExpectedOrderCashFlowResponse expected) {
        if (expected == null
                || expected.expectedAdvanceAmount() == null
                || expected.expectedSenderCollectionAmount() == null
                || expected.expectedReceiverCollectionAmount() == null) {
            throw new IllegalStateException(
                    "Order expected cash flow is incomplete"
            );
        }
    }
}
