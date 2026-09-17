package com.project.order_and_delivery_management.cod.internal.service.impl;

import com.project.order_and_delivery_management.cod.api.dto.request.CodAssignmentCashFlowQuery;
import com.project.order_and_delivery_management.cod.api.dto.response.*;
import com.project.order_and_delivery_management.cod.api.service.CodAssignmentCashFlowQueryService;
import com.project.order_and_delivery_management.cod.internal.entity.CodAdvance;
import com.project.order_and_delivery_management.cod.internal.entity.CodCollection;
import com.project.order_and_delivery_management.cod.internal.entity.CodReceivable;
import com.project.order_and_delivery_management.cod.internal.mapper.CodPickupMapper;
import com.project.order_and_delivery_management.cod.internal.mapper.CodReturnMapper;
import com.project.order_and_delivery_management.cod.internal.repository.*;
import com.project.order_and_delivery_management.core.constant.CodCollectionPayer;
import com.project.order_and_delivery_management.core.constant.CodReceivableStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CodAssignmentCashFlowQueryServiceImpl
        implements CodAssignmentCashFlowQueryService {

    private final CodReceivableRepository receivableRepository;
    private final CodAdvanceRepository advanceRepository;
    private final CodCollectionRepository collectionRepository;
    private final CodReturnReceivableRepository returnReceivableRepository;
    private final CodPickupMapper pickupMapper;
    private final CodReturnMapper returnMapper;

    @Override
    @Transactional(readOnly = true)
    public Map<Long, CodAssignmentCashFlowSnapshot> getForAssignments(
            Collection<CodAssignmentCashFlowQuery> assignments
    ) {
        List<CodAssignmentCashFlowQuery> queries =
                validateAndCopy(assignments);

        if (queries.isEmpty()) {
            return Map.of();
        }

        Set<Long> orderIds = queries.stream()
                .map(CodAssignmentCashFlowQuery::orderId)
                .collect(Collectors.toSet());

        Set<Long> assignmentIds = queries.stream()
                .map(CodAssignmentCashFlowQuery::assignmentId)
                .collect(Collectors.toSet());

        Map<Long, CodReceivable> receivablesByOrder =
                receivableRepository.findByOrderIdIn(orderIds)
                        .stream()
                        .collect(Collectors.toMap(
                                CodReceivable::getOrderId,
                                Function.identity()
                        ));

        if (receivablesByOrder.size() != orderIds.size()) {
            throw new IllegalStateException(
                    "Completed Assignment COD receivable set is incomplete"
            );
        }

        Map<Long, CodAdvance> advancesByAssignment =
                advanceRepository.findByAssignmentIdIn(assignmentIds)
                        .stream()
                        .collect(Collectors.toMap(
                                CodAdvance::getAssignmentId,
                                Function.identity()
                        ));

        Map<Long, EnumMap<CodCollectionPayer, CodCollection>>
                collectionsByAssignment = indexCollections(
                collectionRepository.findByAssignmentIdIn(
                        assignmentIds
                )
        );

        Map<Long, CodReturnSnapshot> returnsByAssignment =
                returnReceivableRepository
                        .findReturnSnapshotsByAssignmentIdIn(
                                assignmentIds
                        )
                        .stream()
                        .map(returnMapper::toSnapshot)
                        .collect(Collectors.toMap(
                                CodReturnSnapshot::assignmentId,
                                Function.identity()
                        ));

        Map<Long, CodAssignmentCashFlowSnapshot> result =
                new HashMap<>();

        for (CodAssignmentCashFlowQuery query : queries) {
            CodReceivable receivable =
                    receivablesByOrder.get(query.orderId());

            CodAssignmentCashFlowSnapshot snapshot = buildSnapshot(
                    query,
                    receivable,
                    advancesByAssignment.get(query.assignmentId()),
                    collectionsByAssignment.getOrDefault(
                            query.assignmentId(),
                            new EnumMap<>(CodCollectionPayer.class)
                    ),
                    returnsByAssignment.get(query.assignmentId())
            );

            result.put(query.assignmentId(), snapshot);
        }

        return Map.copyOf(result);
    }

    private CodAssignmentCashFlowSnapshot buildSnapshot(
            CodAssignmentCashFlowQuery query,
            CodReceivable receivable,
            CodAdvance advance,
            EnumMap<CodCollectionPayer, CodCollection> collections,
            CodReturnSnapshot returnCashFlow
    ) {
        receivable.requireValidSnapshot();
        receivable.requireOrder(query.orderId());

        CodAdvanceSnapshot advanceSnapshot =
                validateAndMapAdvance(query, receivable, advance);

        CodCollectionSnapshot senderCollection =
                validateAndMapCollection(
                        query,
                        receivable,
                        collections.get(CodCollectionPayer.SENDER),
                        CodCollectionPayer.SENDER,
                        receivable.getExpectedSenderCollectionAmount()
                );

        CodCollectionSnapshot receiverCollection =
                validateAndMapCollection(
                        query,
                        receivable,
                        collections.get(CodCollectionPayer.RECEIVER),
                        CodCollectionPayer.RECEIVER,
                        receivable.getExpectedReceiverCollectionAmount()
                );

        validateTerminalState(
                query,
                receivable,
                senderCollection,
                receiverCollection,
                returnCashFlow
        );

        long cashOut = advanceSnapshot == null
                ? 0L
                : advanceSnapshot.amount();

        long cashIn = 0L;

        if (senderCollection != null) {
            cashIn = Math.addExact(
                    cashIn,
                    senderCollection.amount()
            );
        }

        if (receiverCollection != null) {
            cashIn = Math.addExact(
                    cashIn,
                    receiverCollection.amount()
            );
        }

        if (returnCashFlow != null
                && returnCashFlow.returnCollectionId() != null) {
            cashIn = Math.addExact(
                    cashIn,
                    returnCashFlow.totalAmount()
            );
        }

        return new CodAssignmentCashFlowSnapshot(
                query.orderId(),
                query.assignmentId(),
                query.shipperId(),
                receivable.getStatus(),
                advanceSnapshot,
                senderCollection,
                receiverCollection,
                returnCashFlow,
                new CodRecordedCashFlowTotals(
                        cashOut,
                        cashIn,
                        receivable.getCurrency()
                )
        );
    }

    private CodAdvanceSnapshot validateAndMapAdvance(
            CodAssignmentCashFlowQuery query,
            CodReceivable receivable,
            CodAdvance advance
    ) {
        long expectedAmount =
                receivable.getExpectedAdvanceAmount();

        if (expectedAmount == 0) {
            if (advance != null) {
                throw new IllegalStateException(
                        "Zero-advance Assignment contains an advance"
                );
            }

            return null;
        }

        if (advance == null) {
            throw new IllegalStateException(
                    "Completed Assignment is missing its COD advance"
            );
        }

        advance.requireSamePickup(
                receivable.getId(),
                query.assignmentId(),
                query.shipperId(),
                expectedAmount,
                receivable.getCurrency()
        );

        return pickupMapper.toAdvance(advance);
    }

    private CodCollectionSnapshot validateAndMapCollection(
            CodAssignmentCashFlowQuery query,
            CodReceivable receivable,
            CodCollection collection,
            CodCollectionPayer payer,
            long expectedAmount
    ) {
        if (expectedAmount == 0) {
            if (collection != null) {
                throw new IllegalStateException(
                        "Zero-collection obligation contains a collection"
                );
            }

            return null;
        }

        if (collection == null) {
            return null;
        }

        collection.requireSameCollection(
                receivable.getId(),
                query.orderId(),
                query.assignmentId(),
                query.shipperId(),
                payer,
                expectedAmount,
                receivable.getCurrency()
        );

        return pickupMapper.toCollection(
                collection,
                receivable.getStatus()
        );
    }

    private void validateTerminalState(
            CodAssignmentCashFlowQuery query,
            CodReceivable receivable,
            CodCollectionSnapshot senderCollection,
            CodCollectionSnapshot receiverCollection,
            CodReturnSnapshot returnCashFlow
    ) {
        if (receivable.getStatus() == CodReceivableStatus.RETURNED) {
            if (receiverCollection != null) {
                throw new IllegalStateException(
                        "Returned Assignment contains a Receiver collection"
                );
            }

            if (receivable.getExpectedSenderCollectionAmount() > 0
                    && senderCollection == null) {
                throw new IllegalStateException(
                        "Returned Assignment is missing Sender collection"
                );
            }

            requireMatchingReturn(query, returnCashFlow);
            return;
        }

        if (receivable.getStatus() != CodReceivableStatus.NOT_REQUIRED
                && receivable.getStatus()
                != CodReceivableStatus.COLLECTED) {
            throw new IllegalStateException(
                    "Completed delivery has non-terminal COD status "
                            + receivable.getStatus()
            );
        }

        if (returnCashFlow != null) {
            throw new IllegalStateException(
                    "Delivered Assignment contains return cash flow"
            );
        }

        boolean senderCollected = senderCollection != null;
        boolean receiverCollected = receiverCollection != null;

        receivable.requireCollectionState(
                senderCollected,
                receiverCollected
        );
    }

    private void requireMatchingReturn(
            CodAssignmentCashFlowQuery query,
            CodReturnSnapshot snapshot
    ) {
        boolean matches = snapshot != null
                && Objects.equals(
                snapshot.orderId(),
                query.orderId()
        )
                && Objects.equals(
                snapshot.assignmentId(),
                query.assignmentId()
        )
                && Objects.equals(
                snapshot.shipperId(),
                query.shipperId()
        )
                && snapshot.receivableStatus()
                == CodReceivableStatus.RETURNED
                && snapshot.completedAt() != null;

        if (!matches) {
            throw new IllegalStateException(
                    "Returned Assignment cash flow is incomplete"
            );
        }

        boolean collectionMatches =
                snapshot.totalAmount() == 0
                        ? snapshot.returnCollectionId() == null
                        : snapshot.returnCollectionId() != null
                        && snapshot.collectedAt() != null;

        if (!collectionMatches) {
            throw new IllegalStateException(
                    "Return collection does not match its obligation"
            );
        }
    }

    private Map<Long, EnumMap<CodCollectionPayer, CodCollection>>
    indexCollections(List<CodCollection> collections) {
        Map<Long, EnumMap<CodCollectionPayer, CodCollection>> result =
                new HashMap<>();

        for (CodCollection collection : collections) {
            EnumMap<CodCollectionPayer, CodCollection> byPayer =
                    result.computeIfAbsent(
                            collection.getAssignmentId(),
                            ignored -> new EnumMap<>(
                                    CodCollectionPayer.class
                            )
                    );

            if (byPayer.put(
                    collection.getPayer(),
                    collection
            ) != null) {
                throw new IllegalStateException(
                        "Assignment contains duplicate payer collections"
                );
            }
        }

        return result;
    }

    private List<CodAssignmentCashFlowQuery> validateAndCopy(
            Collection<CodAssignmentCashFlowQuery> assignments
    ) {
        if (assignments == null) {
            throw new IllegalArgumentException(
                    "Assignment cash-flow queries are required"
            );
        }

        List<CodAssignmentCashFlowQuery> result =
                List.copyOf(assignments);

        Set<Long> assignmentIds = new HashSet<>();

        for (CodAssignmentCashFlowQuery query : result) {
            if (query == null
                    || query.orderId() == null
                    || query.orderId() <= 0
                    || query.assignmentId() == null
                    || query.assignmentId() <= 0
                    || query.shipperId() == null
                    || query.shipperId() <= 0) {
                throw new IllegalArgumentException(
                        "Assignment cash-flow query is invalid"
                );
            }

            if (!assignmentIds.add(query.assignmentId())) {
                throw new IllegalArgumentException(
                        "Assignment cash-flow query is duplicated"
                );
            }
        }

        return result;
    }
}