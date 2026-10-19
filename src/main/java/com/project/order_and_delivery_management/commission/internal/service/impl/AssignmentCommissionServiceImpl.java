package com.project.order_and_delivery_management.commission.internal.service.impl;

import com.project.order_and_delivery_management.commission.api.dto.request.HoldAssignmentCommissionCommand;
import com.project.order_and_delivery_management.commission.api.dto.request.SettleAssignmentCommissionCommand;
import com.project.order_and_delivery_management.commission.api.dto.response.AssignmentCommissionSnapshot;
import com.project.order_and_delivery_management.commission.api.service.AssignmentCommissionService;
import com.project.order_and_delivery_management.commission.internal.entity.AssignmentCommission;
import com.project.order_and_delivery_management.commission.internal.mapper.AssignmentCommissionMapper;
import com.project.order_and_delivery_management.commission.internal.repository.AssignmentCommissionRepository;
import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.WalletAccountType;
import com.project.order_and_delivery_management.core.constant.WalletReferenceType;
import com.project.order_and_delivery_management.wallet.api.dto.request.WalletPostingCommand;
import com.project.order_and_delivery_management.wallet.api.service.ShipperWalletPostingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class AssignmentCommissionServiceImpl
        implements AssignmentCommissionService {

    private final AssignmentCommissionRepository commissionRepository;
    private final ShipperWalletPostingService walletPostingService;
    private final AssignmentCommissionMapper commissionMapper;

    @Override
    public void hold(HoldAssignmentCommissionCommand command) {
        validateHoldCommand(command);

        long amount = calculateCommission(
                command.commissionBaseAmount()
        );

        AssignmentCommission existing = commissionRepository
                .findByAssignmentIdForUpdate(command.assignmentId())
                .orElse(null);

        if (existing != null) {
            requireSameHold(existing, command, amount);
            return;
        }

        AssignmentCommission commission = createCommission(
                command,
                amount
        );

        commissionRepository.saveAndFlush(commission);
        postHold(commission);
    }

    @Override
    public AssignmentCommissionSnapshot capture(
            SettleAssignmentCommissionCommand command
    ) {
        validateSettleCommand(command);

        AssignmentCommission commission =
                lockCommission(command.assignmentId());

        commission.requireRouting(
                command.assignmentId(),
                command.orderId(),
                command.shipperId()
        );

        boolean newlyCaptured =
                commission.capture(command.occurredAt());

        if (newlyCaptured) {
            commissionRepository.flush();
            postCapture(commission);
        }

        return commissionMapper.toSnapshot(commission);
    }

    @Override
    public void release(SettleAssignmentCommissionCommand command) {
        validateSettleCommand(command);

        AssignmentCommission commission = lockCommission(
                command.assignmentId()
        );

        commission.requireRouting(
                command.assignmentId(),
                command.orderId(),
                command.shipperId()
        );

        if (!commission.release(command.occurredAt())) {
            return;
        }

        commissionRepository.flush();
        postRelease(commission);
    }

    @Override
    public void replace(
            SettleAssignmentCommissionCommand previous,
            HoldAssignmentCommissionCommand next
    ) {
        validateSettleCommand(previous);
        validateHoldCommand(next);

        if (Objects.equals(
                previous.assignmentId(),
                next.assignmentId()
        )) {
            throw new IllegalArgumentException(
                    "Commission replacement requires different Assignments"
            );
        }

        AssignmentCommission previousCommission =
                lockCommission(previous.assignmentId());

        previousCommission.requireRouting(
                previous.assignmentId(),
                previous.orderId(),
                previous.shipperId()
        );

        boolean releaseRequired =
                previousCommission.release(
                        previous.occurredAt()
                );

        long nextAmount = calculateCommission(
                next.commissionBaseAmount()
        );

        AssignmentCommission nextCommission =
                commissionRepository
                        .findByAssignmentIdForUpdate(
                                next.assignmentId()
                        )
                        .orElse(null);

        boolean holdRequired = nextCommission == null;

        if (nextCommission == null) {
            nextCommission = createCommission(
                    next,
                    nextAmount
            );
            nextCommission =
                    commissionRepository.saveAndFlush(
                            nextCommission
                    );
        } else {
            requireSameHold(
                    nextCommission,
                    next,
                    nextAmount
            );
        }

        commissionRepository.flush();

        postReplacementWalletOperations(
                previousCommission,
                releaseRequired,
                nextCommission,
                holdRequired
        );
    }

    private void postReplacementWalletOperations(
            AssignmentCommission previous,
            boolean releaseRequired,
            AssignmentCommission next,
            boolean holdRequired
    ) {
        if (!releaseRequired && !holdRequired) {
            return;
        }

        if (!releaseRequired) {
            postHold(next);
            return;
        }

        if (!holdRequired) {
            postRelease(previous);
            return;
        }

        /*
         * Hai Shipper đã được Assignment khóa theo ID tăng dần.
         * Wallet vẫn được post theo cùng thứ tự để giữ lock order rõ ràng.
         */
        if (previous.getShipperId() < next.getShipperId()) {
            postRelease(previous);
            postHold(next);
        } else {
            postHold(next);
            postRelease(previous);
        }
    }

    private AssignmentCommission createCommission(
            HoldAssignmentCommissionCommand command,
            long amount
    ) {
        return AssignmentCommission.create(
                command.assignmentId(),
                command.orderId(),
                command.shipperId(),
                command.commissionBaseAmount(),
                BaseConstant.ASSIGNMENT_COMMISSION_RATE_PERCENT,
                amount,
                command.currency(),
                command.heldAt()
        );
    }

    private AssignmentCommission lockCommission(
            Long assignmentId
    ) {
        return commissionRepository
                .findByAssignmentIdForUpdate(assignmentId)
                .orElseThrow(() -> new IllegalStateException(
                        "Assignment commission obligation does not exist"
                ));
    }

    private void requireSameHold(
            AssignmentCommission commission,
            HoldAssignmentCommissionCommand command,
            long amount
    ) {
        commission.requireSameHold(
                command.assignmentId(),
                command.orderId(),
                command.shipperId(),
                command.commissionBaseAmount(),
                BaseConstant.ASSIGNMENT_COMMISSION_RATE_PERCENT,
                amount,
                command.currency(),
                command.heldAt()
        );
    }

    private long calculateCommission(Long baseAmount) {
        long amount = BigDecimal
                .valueOf(baseAmount)
                .multiply(BigDecimal.valueOf(
                        BaseConstant
                                .ASSIGNMENT_COMMISSION_RATE_PERCENT
                ))
                .divide(
                        BigDecimal.valueOf(
                                BaseConstant.PERCENT_DENOMINATOR
                        ),
                        0,
                        RoundingMode.HALF_UP
                )
                .longValueExact();

        if (amount <= 0) {
            throw new IllegalStateException(
                    "Calculated assignment commission must be positive"
            );
        }

        return amount;
    }

    private void postHold(AssignmentCommission commission) {
        walletPostingService.hold(
                walletCommand(
                        commission,
                        BaseConstant
                                .COMMISSION_HOLD_OPERATION_KEY_PREFIX,
                        commission.getHeldAt()
                )
        );
    }

    private void postCapture(
            AssignmentCommission commission
    ) {
        walletPostingService.captureHeld(
                walletCommand(
                        commission,
                        BaseConstant
                                .COMMISSION_CAPTURE_OPERATION_KEY_PREFIX,
                        commission.getCapturedAt()
                )
        );
    }

    private void postRelease(
            AssignmentCommission commission
    ) {
        walletPostingService.releaseHeld(
                walletCommand(
                        commission,
                        BaseConstant
                                .COMMISSION_RELEASE_OPERATION_KEY_PREFIX,
                        commission.getReleasedAt()
                )
        );
    }

    private WalletPostingCommand walletCommand(
            AssignmentCommission commission,
            String operationKeyPrefix,
            java.time.Instant occurredAt
    ) {
        return new WalletPostingCommand(
                commission.getShipperId(),
                WalletAccountType.OPERATING,
                commission.getCommissionAmount(),
                commission.getCurrency(),
                operationKeyPrefix
                        + commission.getAssignmentId(),
                WalletReferenceType.ASSIGNMENT,
                commission.getAssignmentId(),
                occurredAt
        );
    }

    private void validateHoldCommand(
            HoldAssignmentCommissionCommand command
    ) {
        if (command == null
                || !isPositive(command.assignmentId())
                || !isPositive(command.orderId())
                || !isPositive(command.shipperId())
                || !isPositive(command.commissionBaseAmount())
                || !BaseConstant.VND_CURRENCY.equals(
                command.currency()
        )
                || command.heldAt() == null) {
            throw new IllegalArgumentException(
                    "Assignment commission hold command is invalid"
            );
        }
    }

    private void validateSettleCommand(
            SettleAssignmentCommissionCommand command
    ) {
        if (command == null
                || !isPositive(command.assignmentId())
                || !isPositive(command.orderId())
                || !isPositive(command.shipperId())
                || command.occurredAt() == null) {
            throw new IllegalArgumentException(
                    "Assignment commission settlement command is invalid"
            );
        }
    }

    private boolean isPositive(Long value) {
        return value != null && value > 0;
    }


}