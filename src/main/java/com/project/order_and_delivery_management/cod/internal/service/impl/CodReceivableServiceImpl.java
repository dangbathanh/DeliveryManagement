package com.project.order_and_delivery_management.cod.internal.service.impl;

import com.project.order_and_delivery_management.cod.api.dto.request.InitCodReceivableCommand;
import com.project.order_and_delivery_management.cod.api.service.CodReceivableService;
import com.project.order_and_delivery_management.cod.internal.entity.CodReceivable;
import com.project.order_and_delivery_management.cod.internal.repository.CodAdvanceRepository;
import com.project.order_and_delivery_management.cod.internal.repository.CodReceivableRepository;
import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.CodReceivableStatus;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class CodReceivableServiceImpl
        implements CodReceivableService {

    private final CodReceivableRepository receivableRepository;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void initForOrder(
            InitCodReceivableCommand command
    ) {
        validateCommand(command);

        CodReceivable existing = receivableRepository
                .findByOrderIdForUpdate(command.orderId())
                .orElse(null);

        if (existing != null) {
            existing.requireSameSnapshot(
                    command.ownerCustomerId(),
                    command.receiverCustomerId(),
                    command.expectedAdvanceAmount(),
                    command.expectedSenderCollectionAmount(),
                    command.expectedReceiverCollectionAmount(),
                    command.currency()
            );
            return;
        }

        CodReceivable receivable = CodReceivable.create(
                command.orderId(),
                command.ownerCustomerId(),
                command.receiverCustomerId(),
                command.expectedAdvanceAmount(),
                command.expectedSenderCollectionAmount(),
                command.expectedReceiverCollectionAmount(),
                command.currency()
        );

        receivableRepository.saveAndFlush(receivable);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void cancelForOrder(
            Long orderId,
            Instant cancelledAt
    ) {
        if (orderId == null || orderId <= 0) {
            throw new IllegalArgumentException(
                    "Order ID must be greater than zero"
            );
        }

        if (cancelledAt == null) {
            throw new IllegalArgumentException(
                    "COD cancellation time is required"
            );
        }

        CodReceivable receivable = receivableRepository
                .findByOrderIdForUpdate(orderId)
                .orElseThrow(() -> new IllegalStateException(
                        "Order does not have a COD receivable"
                ));

        receivable.cancel(cancelledAt);
        receivableRepository.flush();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public CodReceivableStatus requireReadyForDeliveryCompletion(
            Long orderId
    ) {
        if (orderId == null || orderId <= 0) {
            throw new IllegalArgumentException(
                    "Order ID must be greater than zero"
            );
        }

        CodReceivable receivable = receivableRepository
                .findByOrderIdForUpdate(orderId)
                .orElseThrow(() -> new IllegalStateException(
                        "Order does not have a COD receivable"
                ));

        CodReceivableStatus status = receivable.getStatus();

        if (status != CodReceivableStatus.NOT_REQUIRED
                && status != CodReceivableStatus.COLLECTED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.DELIVERY_CASH_COLLECTION_INCOMPLETE
            );
        }

        return status;
    }

    private void validateCommand(
            InitCodReceivableCommand command
    ) {
        if (command == null
                || command.expectedAdvanceAmount() == null
                || command.expectedSenderCollectionAmount() == null
                || command.expectedReceiverCollectionAmount() == null) {
            throw new IllegalArgumentException(
                    "COD initialization command is incomplete"
            );
        }

        if (command.expectedAdvanceAmount()
                > BaseConstant.ORDER_MAX_GOODS_COLLECTION_AMOUNT_VND) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    ErrorCode.ORDER_GOODS_COLLECTION_AMOUNT_OUT_OF_RANGE,
                    0,
                    BaseConstant.ORDER_MAX_GOODS_COLLECTION_AMOUNT_VND
            );
        }

        if (!BaseConstant.VND_CURRENCY.equals(
                command.currency()
        )) {
            throw new IllegalArgumentException(
                    "COD receivable currency must be VND"
            );
        }
    }
}