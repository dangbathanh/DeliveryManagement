package com.project.order_and_delivery_management.cod.internal.service.impl;

import com.project.order_and_delivery_management.cod.api.dto.request.CompleteCodReturnCommand;
import com.project.order_and_delivery_management.cod.api.dto.request.StartCodReturnCommand;
import com.project.order_and_delivery_management.cod.api.dto.response.CodReturnSnapshot;
import com.project.order_and_delivery_management.cod.api.service.CodReturnService;
import com.project.order_and_delivery_management.cod.internal.entity.*;
import com.project.order_and_delivery_management.cod.internal.mapper.CodReturnMapper;
import com.project.order_and_delivery_management.cod.internal.repository.*;
import com.project.order_and_delivery_management.core.constant.*;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class CodReturnServiceImpl implements CodReturnService {

    private final CodReceivableRepository receivableRepository;
    private final CodAdvanceRepository advanceRepository;
    private final CodCollectionRepository collectionRepository;
    private final CodReturnReceivableRepository returnReceivableRepository;
    private final CodReturnCollectionRepository returnCollectionRepository;
    private final CodReturnMapper returnMapper;

    @Override
    public CodReturnSnapshot startReturn(StartCodReturnCommand command) {
        if (command == null) {
            throw new IllegalArgumentException("COD return command is required");
        }
        validateIdentity(command.orderId(), command.assignmentId(), command.shipperId());
        if (command.startedAt() == null) {
            throw new IllegalArgumentException("Return start time is required");
        }
        if (command.returnFeeAmount() == null || command.returnFeePayer() == null) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, ErrorCode.ORDER_RETURN_PRICING_MISSING);
        }
        if (command.returnFeeAmount() < 0
                || command.returnFeePayer() != ShippingFeePayer.SENDER
                || !BaseConstant.VND_CURRENCY.equals(command.currency())) {
            throw new IllegalStateException("Order return pricing snapshot is invalid");
        }

        LockedReturnState state = lockState(
                command.orderId(), command.assignmentId(), command.shipperId());
        if (!Objects.equals(state.receivable().getCurrency(), command.currency())) {
            throw new IllegalStateException("Order and COD currencies do not match");
        }
        if (state.obligation() != null) {
            requireStoredReturn(state);
            if (!Objects.equals(state.obligation().getReturnFeeAmount(), command.returnFeeAmount())) {
                throw new IllegalStateException(
                        "Return replay pricing does not match stored obligation");
            }
            return returnMapper.toSnapshot(
                    state.receivable(), state.obligation(), state.collection());
        }
        if (state.collection() != null || isReturnState(state.receivable())) {
            throw new IllegalStateException("COD return state exists without an obligation");
        }

        state.receivable().requireDeliveryMoneyState();
        Instant startedAt = command.startedAt().truncatedTo(ChronoUnit.MICROS);
        if (state.lastMoneyAt() != null && startedAt.isBefore(state.lastMoneyAt())) {
            throw new IllegalArgumentException(
                    "Return start cannot precede recorded pickup money");
        }

        CodReturnReceivable obligation = CodReturnReceivable.create(
                state.receivable().getId(),
                command.orderId(),
                command.assignmentId(),
                command.shipperId(),
                state.advance() == null ? null : state.advance().getId(),
                state.advance() == null ? 0L : state.advance().getAmount(),
                state.receivable().calculateReturnOutboundShippingFee(),
                command.returnFeeAmount(),
                command.currency(),
                startedAt
        );
        state.receivable().startReturn();
        obligation = returnReceivableRepository.saveAndFlush(obligation);
        return returnMapper.toSnapshot(state.receivable(), obligation, null);
    }

    @Override
    public CodReturnSnapshot completeReturn(CompleteCodReturnCommand command) {
        if (command == null || command.completedAt() == null) {
            throw new IllegalArgumentException("COD return completion command is incomplete");
        }
        validateIdentity(command.orderId(), command.assignmentId(), command.shipperId());
        LockedReturnState state = lockState(
                command.orderId(), command.assignmentId(), command.shipperId());

        if (state.obligation() == null) {
            if (isReturnState(state.receivable()) || state.collection() != null) {
                throw new IllegalStateException("Returning COD is missing its obligation");
            }
            throw new BusinessException(HttpStatus.CONFLICT, ErrorCode.COD_RETURN_NOT_ALLOWED);
        }
        requireStoredReturn(state);
        if (state.receivable().getStatus() == CodReceivableStatus.RETURNED) {
            return returnMapper.toSnapshot(
                    state.receivable(), state.obligation(), state.collection());
        }

        Instant completedAt = command.completedAt().truncatedTo(ChronoUnit.MICROS);
        if (completedAt.isBefore(state.obligation().getStartedAt())) {
            throw new IllegalArgumentException("Return completion cannot precede return start");
        }
        CodReturnCollection collection = null;
        if (state.obligation().getTotalAmount() > 0) {
            collection = returnCollectionRepository.save(
                    CodReturnCollection.create(state.obligation(), completedAt));
        }
        state.obligation().complete(completedAt);
        state.receivable().completeReturn();
        returnReceivableRepository.flush();

        LockedReturnState completed = new LockedReturnState(
                state.receivable(), state.advance(), state.lastMoneyAt(),
                state.obligation(), collection);
        requireStoredReturn(completed);
        return returnMapper.toSnapshot(
                completed.receivable(), completed.obligation(), completed.collection());
    }

    @Override
    public CodReturnSnapshot requireReturnState(
            Long orderId, Long assignmentId, Long shipperId
    ) {
        validateIdentity(orderId, assignmentId, shipperId);
        LockedReturnState state = lockState(orderId, assignmentId, shipperId);
        requireStoredReturn(state);
        return returnMapper.toSnapshot(
                state.receivable(), state.obligation(), state.collection());
    }

    @Override
    @Transactional(readOnly = true)
    public CodReturnSnapshot getForAssignment(
            Long orderId,
            Long assignmentId,
            Long shipperId
    ) {
        validateIdentity(orderId, assignmentId, shipperId);

        CodReturnProjection projection = returnReceivableRepository
                .findReturnSnapshot(orderId, assignmentId, shipperId)
                .orElseThrow(() -> new IllegalStateException(
                        "Returning Assignment is missing its return cash flow"));

        return returnMapper.toSnapshot(projection);
    }

    private LockedReturnState lockState(Long orderId, Long assignmentId, Long shipperId) {
        // Caller đã khóa Order → Assignment.
        CodReceivable receivable = receivableRepository.findByOrderIdForUpdate(orderId)
                .orElseThrow(() -> new IllegalStateException(
                        "Order does not have a COD receivable"));
        if (receivable.getStatus() == CodReceivableStatus.CANCELLED) {
            throw new BusinessException(HttpStatus.CONFLICT, ErrorCode.COD_RETURN_NOT_ALLOWED);
        }
        receivable.requireValidSnapshot();
        receivable.requireOrder(orderId);

        CodAdvance advance = advanceRepository.findByOrderIdForUpdate(orderId).orElse(null);
        Instant lastMoneyAt = validateAdvance(receivable, advance, assignmentId, shipperId);
        List<CodCollection> existingCollections =
                collectionRepository.findByOrderIdForUpdate(orderId);
        EnumMap<CodCollectionPayer, CodCollection> collections =
                new EnumMap<>(CodCollectionPayer.class);

        for (CodCollection collection : existingCollections) {
            CodCollectionPayer payer = collection.getPayer();
            if (payer == null) {
                throw new IllegalStateException("Collection payer is missing");
            }
            long expectedAmount = payer == CodCollectionPayer.SENDER
                    ? receivable.getExpectedSenderCollectionAmount()
                    : receivable.getExpectedReceiverCollectionAmount();
            if (expectedAmount <= 0 || collection.getCollectedAt() == null) {
                throw new IllegalStateException(
                        "Recorded collection has no valid obligation or time");
            }
            collection.requireSameCollection(
                    receivable.getId(), orderId, assignmentId, shipperId,
                    payer, expectedAmount, receivable.getCurrency());
            if (collections.put(payer, collection) != null) {
                throw new IllegalStateException("Multiple collections exist for the same payer");
            }
            if (advance != null
                    && collection.getCollectedAt().isBefore(advance.getAdvancedAt())) {
                throw new IllegalStateException("Collection precedes the pickup advance");
            }
            if (lastMoneyAt == null || collection.getCollectedAt().isAfter(lastMoneyAt)) {
                lastMoneyAt = collection.getCollectedAt();
            }
        }

        boolean senderCollected = collections.containsKey(CodCollectionPayer.SENDER);
        boolean receiverCollected = collections.containsKey(CodCollectionPayer.RECEIVER);
        if (!isReturnState(receivable)) {
            receivable.requireCollectionState(senderCollected, receiverCollected);
        }
        if (receivable.getExpectedSenderCollectionAmount() > 0 && !senderCollected) {
            throw new IllegalStateException(
                    "Picked-up Order is missing its Sender collection");
        }

        CodReturnReceivable obligation =
                returnReceivableRepository.findByOrderIdForUpdate(orderId).orElse(null);
        CodReturnCollection returnCollection =
                returnCollectionRepository.findByOrderIdForUpdate(orderId).orElse(null);
        if (receiverCollected) {
            if (isReturnState(receivable) || obligation != null || returnCollection != null) {
                throw new IllegalStateException(
                        "Returned COD also contains a Receiver collection");
            }
            throw new BusinessException(
                    HttpStatus.CONFLICT, ErrorCode.COD_RETURN_RECEIVER_ALREADY_COLLECTED);
        }
        if (obligation != null) {
            obligation.requireAssignment(orderId, assignmentId, shipperId);
        }
        return new LockedReturnState(
                receivable, advance, lastMoneyAt, obligation, returnCollection);
    }

    private Instant validateAdvance(
            CodReceivable receivable, CodAdvance advance, Long assignmentId, Long shipperId
    ) {
        long expectedAmount = receivable.getExpectedAdvanceAmount();
        if (expectedAmount == 0) {
            if (advance != null) {
                throw new IllegalStateException("An advance exists for a zero-advance Order");
            }
            return null;
        }
        if (advance == null || advance.getAdvancedAt() == null
                || !Objects.equals(advance.getOrderId(), receivable.getOrderId())) {
            throw new IllegalStateException(
                    "Picked-up Order is missing a valid COD advance");
        }
        advance.requireSamePickup(
                receivable.getId(), assignmentId, shipperId,
                expectedAmount, receivable.getCurrency());
        return advance.getAdvancedAt();
    }

    private void requireStoredReturn(LockedReturnState state) {
        CodReturnReceivable obligation = state.obligation();
        if (obligation == null) {
            throw new IllegalStateException("COD return obligation is missing");
        }
        obligation.requireValid();
        requireOriginalCodMatches(state);
        requireReturnTimeline(state);

        CodReceivableStatus status = state.receivable().getStatus();
        if (status == CodReceivableStatus.RETURNING) {
            requirePendingReturn(state);
            return;
        }
        if (status == CodReceivableStatus.RETURNED) {
            requireCompletedReturn(state);
            return;
        }
        throw new IllegalStateException(
                "COD and return obligation statuses are inconsistent");
    }

    private void requireOriginalCodMatches(LockedReturnState state) {
        CodReceivable receivable = state.receivable();
        CodReturnReceivable obligation = state.obligation();
        boolean sameReceivable =
                Objects.equals(obligation.getReceivableId(), receivable.getId())
                        && Objects.equals(obligation.getOrderId(), receivable.getOrderId());
        if (!sameReceivable) {
            throw new IllegalStateException(
                    "Return obligation belongs to a different COD receivable");
        }

        Long advanceId = state.advance() == null ? null : state.advance().getId();
        long advanceAmount = state.advance() == null ? 0L : state.advance().getAmount();
        boolean sameAdvance = Objects.equals(obligation.getAdvanceId(), advanceId)
                && obligation.getAdvanceRecoveryAmount() == advanceAmount;
        if (!sameAdvance) {
            throw new IllegalStateException(
                    "Return recovery does not match the recorded advance");
        }
        long outboundFee = receivable.calculateReturnOutboundShippingFee();
        if (obligation.getOutboundShippingFeeAmount() != outboundFee) {
            throw new IllegalStateException(
                    "Return outbound fee does not match the original COD snapshot");
        }
        if (!Objects.equals(obligation.getCurrency(), receivable.getCurrency())) {
            throw new IllegalStateException(
                    "Return and original COD currencies do not match");
        }
    }

    private void requireReturnTimeline(LockedReturnState state) {
        if (state.lastMoneyAt() == null) {
            return;
        }
        if (state.obligation().getStartedAt().isBefore(state.lastMoneyAt())) {
            throw new IllegalStateException("Return start precedes recorded pickup money");
        }
    }

    private void requirePendingReturn(LockedReturnState state) {
        if (state.obligation().getCompletedAt() != null) {
            throw new IllegalStateException("Pending return already has a completion time");
        }
        if (state.collection() != null) {
            throw new IllegalStateException("Pending return already has a collection");
        }
    }

    private void requireCompletedReturn(LockedReturnState state) {
        CodReturnReceivable obligation = state.obligation();
        CodReturnCollection collection = state.collection();
        if (obligation.getCompletedAt() == null) {
            throw new IllegalStateException("Completed return is missing its completion time");
        }
        if (obligation.getTotalAmount() == 0) {
            if (collection != null) {
                throw new IllegalStateException(
                        "A zero-amount return must not have a collection");
            }
            return;
        }
        if (collection == null) {
            throw new IllegalStateException("Completed return is missing its collection");
        }
        collection.requireSameObligation(obligation);
        if (!Objects.equals(collection.getCollectedAt(), obligation.getCompletedAt())) {
            throw new IllegalStateException(
                    "Return completion and collection times do not match");
        }
    }

    private boolean isReturnState(CodReceivable receivable) {
        return receivable.getStatus() == CodReceivableStatus.RETURNING
                || receivable.getStatus() == CodReceivableStatus.RETURNED;
    }

    private void validateIdentity(Long orderId, Long assignmentId, Long shipperId) {
        if (orderId == null || orderId <= 0
                || assignmentId == null || assignmentId <= 0
                || shipperId == null || shipperId <= 0) {
            throw new IllegalArgumentException("COD return identity is invalid");
        }
    }

    private record LockedReturnState(
            CodReceivable receivable,
            CodAdvance advance,
            Instant lastMoneyAt,
            CodReturnReceivable obligation,
            CodReturnCollection collection
    ) {
    }
}
