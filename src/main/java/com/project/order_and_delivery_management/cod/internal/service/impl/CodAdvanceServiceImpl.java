package com.project.order_and_delivery_management.cod.internal.service.impl;

import com.project.order_and_delivery_management.cod.api.dto.request.RecordCodAdvanceCommand;
import com.project.order_and_delivery_management.cod.api.dto.response.CodAdvanceSnapshot;
import com.project.order_and_delivery_management.cod.api.service.CodAdvanceService;
import com.project.order_and_delivery_management.cod.internal.entity.CodAdvance;
import com.project.order_and_delivery_management.cod.internal.entity.CodReceivable;
import com.project.order_and_delivery_management.cod.internal.mapper.CodPickupMapper;
import com.project.order_and_delivery_management.cod.internal.repository.CodAdvanceRepository;
import com.project.order_and_delivery_management.cod.internal.repository.CodReceivableRepository;
import com.project.order_and_delivery_management.core.constant.CodReceivableStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@RequiredArgsConstructor
public class CodAdvanceServiceImpl implements CodAdvanceService {

    private final CodReceivableRepository receivableRepository;
    private final CodAdvanceRepository advanceRepository;
    private final CodPickupMapper pickupMapper;


    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public CodAdvanceSnapshot recordForPickup(
            RecordCodAdvanceCommand command
    ) {
        validateCommand(command);

        CodReceivable receivable = receivableRepository
                .findByOrderIdForUpdate(command.orderId())
                .orElseThrow(() -> new IllegalStateException(
                        "Order does not have a COD receivable"
                ));

        receivable.requireDeliveryMoneyState();

        Long expectedAmount = receivable.getExpectedAdvanceAmount();

        CodAdvance existingAdvance = advanceRepository
                .findByOrderIdForUpdate(command.orderId())
                .orElse(null);

        if (expectedAmount == 0) {
            if (existingAdvance != null) {
                throw new IllegalStateException(
                        "A COD advance already exists for a zero-advance order"
                );
            }

            return pickupMapper.noAdvance(command, receivable);
        }

        if (existingAdvance != null) {
            existingAdvance.requireSamePickup(
                    receivable.getId(),
                    command.assignmentId(),
                    command.shipperId(),
                    expectedAmount,
                    receivable.getCurrency()
            );

            return pickupMapper.toAdvance(existingAdvance);
        }

        CodAdvance advance = CodAdvance.create(
                receivable.getId(),
                command.orderId(),
                command.assignmentId(),
                command.shipperId(),
                expectedAmount,
                receivable.getCurrency(),
                command.advancedAt()
        );

        advance = advanceRepository.saveAndFlush(advance);

        return pickupMapper.toAdvance(advance);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public CodAdvanceSnapshot requireRecordedForPickup(RecordCodAdvanceCommand command) {
        validateCommand(command);

        CodReceivable receivable = receivableRepository
                .findByOrderIdForUpdate(command.orderId())
                .orElseThrow(() -> new IllegalStateException(
                        "Order does not have a COD receivable"));

        receivable.requireValidSnapshot();
        receivable.requireOrder(command.orderId());
        receivable.requirePickupHistoryState();

        CodAdvance advance = advanceRepository
                .findByOrderIdForUpdate(command.orderId())
                .orElse(null);

        long expectedAmount = receivable.getExpectedAdvanceAmount();

        if (expectedAmount == 0) {
            if (advance != null) {
                throw new IllegalStateException("Zero-advance Order contains an advance");
            }
            return pickupMapper.noAdvance(command, receivable);
        }

        if (advance == null) {
            throw new IllegalStateException("Picked-up Order is missing its COD advance");
        }

        advance.requireSamePickup(
                receivable.getId(),
                command.assignmentId(),
                command.shipperId(),
                expectedAmount,
                receivable.getCurrency());

        if (!Objects.equals(advance.getOrderId(), command.orderId())) {
            throw new IllegalStateException("Recorded advance Order does not match");
        }

        if (!Objects.equals(advance.getAdvancedAt(), command.advancedAt())) {
            throw new IllegalStateException("Recorded advance pickup time does not match");
        }

        return pickupMapper.toAdvance(advance);
    }

    private void validateCommand(RecordCodAdvanceCommand command) {
        if (command == null
                || command.orderId() == null
                || command.assignmentId() == null
                || command.shipperId() == null
                || command.advancedAt() == null) {
            throw new IllegalArgumentException(
                    "COD advance command is incomplete"
            );
        }
    }

}
