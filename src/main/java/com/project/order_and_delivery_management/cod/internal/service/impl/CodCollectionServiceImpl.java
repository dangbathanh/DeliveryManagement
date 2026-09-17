package com.project.order_and_delivery_management.cod.internal.service.impl;

import com.project.order_and_delivery_management.cod.api.dto.request.RecordCodCollectionCommand;
import com.project.order_and_delivery_management.cod.api.dto.response.CodCollectionSnapshot;
import com.project.order_and_delivery_management.cod.api.service.CodCollectionService;
import com.project.order_and_delivery_management.cod.api.service.CodReturnService;
import com.project.order_and_delivery_management.cod.internal.entity.CodAdvance;
import com.project.order_and_delivery_management.cod.internal.entity.CodCollection;
import com.project.order_and_delivery_management.cod.internal.entity.CodReceivable;
import com.project.order_and_delivery_management.cod.internal.mapper.CodPickupMapper;
import com.project.order_and_delivery_management.cod.internal.repository.CodAdvanceRepository;
import com.project.order_and_delivery_management.cod.internal.repository.CodCollectionRepository;
import com.project.order_and_delivery_management.cod.internal.repository.CodReceivableRepository;
import com.project.order_and_delivery_management.core.constant.CodCollectionPayer;
import com.project.order_and_delivery_management.core.constant.CodReceivableStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class CodCollectionServiceImpl implements CodCollectionService {

    private final CodReceivableRepository receivableRepository;
    private final CodAdvanceRepository advanceRepository;
    private final CodCollectionRepository collectionRepository;

    private final CodPickupMapper pickupMapper;
    private final CodReturnService codReturnService;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public CodCollectionSnapshot recordSenderCollectionForPickup(
            RecordCodCollectionCommand command
    ) {
        return record(command, CodCollectionPayer.SENDER);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public CodCollectionSnapshot recordReceiverCollection(
            RecordCodCollectionCommand command
    ) {
        return record(command, CodCollectionPayer.RECEIVER);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public CodCollectionSnapshot requireRecordedSenderCollection(
            RecordCodCollectionCommand command
    ) {
        validateCommand(command);

        CodReceivable receivable = receivableRepository
                .findByOrderIdForUpdate(command.orderId())
                .orElseThrow(() -> new IllegalStateException(
                        "Order does not have a COD receivable"));

        receivable.requireValidSnapshot();
        receivable.requireOrder(command.orderId());
        receivable.requirePickupHistoryState();

        requireAdvance(receivable, command);

        EnumMap<CodCollectionPayer, CodCollection> collections =
                validateExistingCollections(
                        receivable,
                        command,
                        collectionRepository.findByOrderIdForUpdate(command.orderId()));

        boolean returning = receivable.getStatus() == CodReceivableStatus.RETURNING
                || receivable.getStatus() == CodReceivableStatus.RETURNED;

        if (returning) {
            codReturnService.requireReturnState(
                    command.orderId(), command.assignmentId(), command.shipperId());
        } else {
            receivable.requireCollectionState(
                    collections.containsKey(CodCollectionPayer.SENDER),
                    collections.containsKey(CodCollectionPayer.RECEIVER));
        }

        CodCollection senderCollection = collections.get(CodCollectionPayer.SENDER);
        long expectedAmount = receivable.getExpectedSenderCollectionAmount();

        if (expectedAmount == 0) {
            return pickupMapper.noCollection(
                    command, receivable, CodCollectionPayer.SENDER);
        }

        if (senderCollection == null) {
            throw new IllegalStateException(
                    "Picked-up Order is missing its Sender collection");
        }

        if (!Objects.equals(senderCollection.getCollectedAt(), command.collectedAt())) {
            throw new IllegalStateException(
                    "Recorded Sender collection pickup time does not match");
        }

        return pickupMapper.toCollection(senderCollection, receivable.getStatus());
    }

    private CodCollectionSnapshot record(
            RecordCodCollectionCommand command,
            CodCollectionPayer payer
    ) {
        validateCommand(command);

        CodReceivable receivable = receivableRepository
                .findByOrderIdForUpdate(command.orderId())
                .orElseThrow(() -> new IllegalStateException(
                        "Order does not have a COD receivable"
                ));

        receivable.requireDeliveryMoneyState();

        // Caller already holds Order and Assignment locks.
        // COD lock order: receivable → advance → collections.
        requireAdvance(receivable, command);

        List<CodCollection> existingCollections =
                collectionRepository.findByOrderIdForUpdate(command.orderId());

        EnumMap<CodCollectionPayer, CodCollection> collections =
                validateExistingCollections(receivable, command, existingCollections);

        boolean senderCollected = collections.containsKey(CodCollectionPayer.SENDER);
        boolean receiverCollected = collections.containsKey(CodCollectionPayer.RECEIVER);

        receivable.requireCollectionState(senderCollected, receiverCollected);

        if (payer == CodCollectionPayer.RECEIVER
                && receivable.getExpectedSenderCollectionAmount() > 0
                && !senderCollected) {
            throw new IllegalStateException(
                    "Picked-up Order is missing its Sender collection"
            );
        }

        long amount = expectedAmount(receivable, payer);
        CodCollection existing = collections.get(payer);

        if (existing != null) {
            return pickupMapper.toCollection(existing, receivable.getStatus());
        }

        if (amount == 0) {
            return pickupMapper.noCollection(command, receivable, payer);
        }

        CodCollection collection = CodCollection.create(
                receivable.getId(),
                command.orderId(),
                command.assignmentId(),
                command.shipperId(),
                payer,
                amount,
                receivable.getCurrency(),
                command.collectedAt()
        );

        receivable.markCollected(payer, senderCollected, receiverCollected);
        collection = collectionRepository.saveAndFlush(collection);

        return pickupMapper.toCollection(collection, receivable.getStatus());
    }

    private void requireAdvance(
            CodReceivable receivable,
            RecordCodCollectionCommand command
    ) {
        CodAdvance advance = advanceRepository
                .findByOrderIdForUpdate(command.orderId())
                .orElse(null);

        long expectedAdvance = receivable.getExpectedAdvanceAmount();

        if (expectedAdvance == 0) {
            if (advance != null) {
                throw new IllegalStateException(
                        "An advance exists for a zero-advance Order"
                );
            }
            return;
        }

        if (advance == null) {
            throw new IllegalStateException(
                    "COD advance must exist before recording collections"
            );
        }

        advance.requireSamePickup(
                receivable.getId(),
                command.assignmentId(),
                command.shipperId(),
                expectedAdvance,
                receivable.getCurrency()
        );
    }

    private EnumMap<CodCollectionPayer, CodCollection> validateExistingCollections(
            CodReceivable receivable,
            RecordCodCollectionCommand command,
            List<CodCollection> existingCollections
    ) {
        EnumMap<CodCollectionPayer, CodCollection> result =
                new EnumMap<>(CodCollectionPayer.class);

        for (CodCollection collection : existingCollections) {
            CodCollectionPayer payer = collection.getPayer();

            if (payer == null) {
                throw new IllegalStateException("COD collection payer is missing");
            }

            long expectedAmount = expectedAmount(receivable, payer);

            if (expectedAmount == 0) {
                throw new IllegalStateException(
                        "A collection exists for a zero-collection obligation"
                );
            }

            collection.requireSameCollection(
                    receivable.getId(),
                    command.orderId(),
                    command.assignmentId(),
                    command.shipperId(),
                    payer,
                    expectedAmount,
                    receivable.getCurrency()
            );

            if (result.put(payer, collection) != null) {
                throw new IllegalStateException(
                        "Multiple COD collections exist for the same payer"
                );
            }
        }

        return result;
    }

    private long expectedAmount(
            CodReceivable receivable,
            CodCollectionPayer payer
    ) {
        return switch (payer) {
            case SENDER -> receivable.getExpectedSenderCollectionAmount();
            case RECEIVER -> receivable.getExpectedReceiverCollectionAmount();
        };
    }

    private void validateCommand(RecordCodCollectionCommand command) {
        if (command == null
                || command.orderId() == null || command.orderId() <= 0
                || command.assignmentId() == null || command.assignmentId() <= 0
                || command.shipperId() == null || command.shipperId() <= 0
                || command.collectedAt() == null) {
            throw new IllegalArgumentException(
                    "COD collection command is incomplete or invalid"
            );
        }
    }
}
