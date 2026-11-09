package com.project.delivery.settlement.internal.service.impl;

import com.project.delivery.commission.api.dto.request.SettleAssignmentCommissionCommand;
import com.project.delivery.commission.api.dto.response.AssignmentCommissionSnapshot;
import com.project.delivery.commission.api.service.AssignmentCommissionService;
import com.project.delivery.core.constant.AssignmentCommissionStatus;
import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.OrderOutcomeType;
import com.project.delivery.core.constant.ShippingFeePayer;
import com.project.delivery.core.constant.ShippingFeePaymentMethod;
import com.project.delivery.core.constant.WalletAccountType;
import com.project.delivery.core.constant.WalletReferenceType;
import com.project.delivery.settlement.api.dto.request.SettleAssignmentCommand;
import com.project.delivery.settlement.api.dto.response.AssignmentSettlementSnapshot;
import com.project.delivery.settlement.api.service.AssignmentSettlementService;
import com.project.delivery.settlement.internal.entity.AssignmentSettlement;
import com.project.delivery.settlement.internal.mapper.AssignmentSettlementMapper;
import com.project.delivery.settlement.internal.model.AssignmentSettlementAmounts;
import com.project.delivery.settlement.internal.repository.AssignmentSettlementRepository;
import com.project.delivery.wallet.api.dto.request.WalletPostingCommand;
import com.project.delivery.wallet.api.service.ShipperWalletPostingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class AssignmentSettlementServiceImpl
        implements AssignmentSettlementService {

    private final AssignmentSettlementRepository settlementRepository;
    private final AssignmentSettlementMapper settlementMapper;
    private final AssignmentCommissionService commissionService;
    private final ShipperWalletPostingService walletPostingService;

    @Override
    public AssignmentSettlementSnapshot settle(
            SettleAssignmentCommand command
    ) {
        validateCommand(command);

        AssignmentSettlement existing =
                settlementRepository
                        .findByAssignmentIdForUpdate(
                                command.assignmentId()
                        )
                        .orElse(null);

        AssignmentCommissionSnapshot commission =
                captureCommission(command);

        requireCommissionMatches(command, commission);

        AssignmentSettlementAmounts amounts =
                calculateAmounts(command, commission);

        AssignmentSettlement candidate =
                createSettlement(command, amounts);

        if (existing != null) {
            existing.requireSame(candidate);
        }

        creditWallet(command, amounts);

        if (existing != null) {
            return settlementMapper.toSnapshot(existing);
        }

        AssignmentSettlement saved =
                settlementRepository.saveAndFlush(candidate);

        return settlementMapper.toSnapshot(saved);
    }

    private AssignmentCommissionSnapshot captureCommission(
            SettleAssignmentCommand command
    ) {
        return commissionService.capture(
                new SettleAssignmentCommissionCommand(
                        command.assignmentId(),
                        command.orderId(),
                        command.shipperId(),
                        command.settledAt()
                )
        );
    }

    private void requireCommissionMatches(
            SettleAssignmentCommand command,
            AssignmentCommissionSnapshot commission
    ) {
        boolean matches =
                commission != null
                        && commission.status()
                        == AssignmentCommissionStatus.CAPTURED
                        && Objects.equals(
                        commission.assignmentId(),
                        command.assignmentId()
                )
                        && Objects.equals(
                        commission.orderId(),
                        command.orderId()
                )
                        && Objects.equals(
                        commission.shipperId(),
                        command.shipperId()
                )
                        && commission.commissionBaseAmount()
                        == command.grossShippingFee()
                        && Objects.equals(
                        commission.currency(),
                        command.currency()
                )
                        && Objects.equals(
                        commission.capturedAt(),
                        command.settledAt()
                )
                        && commission.commissionAmount() > 0;

        if (!matches) {
            throw new IllegalStateException(
                    "Captured commission does not match assignment settlement"
            );
        }
    }

    private AssignmentSettlementAmounts calculateAmounts(
            SettleAssignmentCommand command,
            AssignmentCommissionSnapshot commission
    ) {
        long cashShippingFeeAmount =
                command.shippingFeePaymentMethod()
                        == ShippingFeePaymentMethod.CASH
                        ? command.payableShippingFee()
                        : 0L;

        long onlineShippingFeeAmount =
                command.shippingFeePaymentMethod()
                        == ShippingFeePaymentMethod.ONLINE
                        ? command.payableShippingFee()
                        : 0L;

        long returnEarningAmount =
                command.outcome() == OrderOutcomeType.RETURN
                        ? command.returnFeeAmount()
                        : 0L;

        long cashReturnFeeAmount = returnEarningAmount;

        long walletCreditAmount = Math.addExact(
                onlineShippingFeeAmount,
                command.shippingDiscountAmount()
        );

        long grossEarningAmount = Math.addExact(
                command.grossShippingFee(),
                returnEarningAmount
        );

        long outboundCommissionAmount =
                commission.commissionAmount();

        long returnCommissionAmount = 0L;

        long totalCommission = Math.addExact(
                outboundCommissionAmount,
                returnCommissionAmount
        );

        long netEarningAmount = Math.subtractExact(
                grossEarningAmount,
                totalCommission
        );

        return new AssignmentSettlementAmounts(
                command.grossShippingFee(),
                returnEarningAmount,
                grossEarningAmount,
                cashShippingFeeAmount,
                cashReturnFeeAmount,
                onlineShippingFeeAmount,
                command.shippingDiscountAmount(),
                walletCreditAmount,
                outboundCommissionAmount,
                returnCommissionAmount,
                netEarningAmount
        );
    }

    private AssignmentSettlement createSettlement(
            SettleAssignmentCommand command,
            AssignmentSettlementAmounts amounts
    ) {
        return AssignmentSettlement.create(
                command.assignmentId(),
                command.orderId(),
                command.shipperId(),
                command.outcome(),
                amounts.outboundEarningAmount(),
                amounts.returnEarningAmount(),
                amounts.grossEarningAmount(),
                amounts.cashShippingFeeAmount(),
                amounts.cashReturnFeeAmount(),
                amounts.onlineShippingFeeAmount(),
                amounts.voucherSubsidyAmount(),
                amounts.walletCreditAmount(),
                amounts.outboundCommissionAmount(),
                amounts.returnCommissionAmount(),
                amounts.netEarningAmount(),
                command.currency(),
                command.settledAt()
        );
    }

    private void creditWallet(
            SettleAssignmentCommand command,
            AssignmentSettlementAmounts amounts
    ) {
        if (amounts.walletCreditAmount() == 0) {
            return;
        }

        walletPostingService.creditAvailable(
                new WalletPostingCommand(
                        command.shipperId(),
                        WalletAccountType.EARNINGS,
                        amounts.walletCreditAmount(),
                        command.currency(),
                        BaseConstant
                                .SETTLEMENT_CREDIT_OPERATION_KEY_PREFIX
                                + command.assignmentId(),
                        WalletReferenceType.ASSIGNMENT,
                        command.assignmentId(),
                        command.settledAt()
                )
        );
    }

    private void validateCommand(
            SettleAssignmentCommand command
    ) {
        if (command == null
                || !isPositive(command.assignmentId())
                || !isPositive(command.orderId())
                || !isPositive(command.shipperId())
                || command.outcome() == null
                || command.shippingFeePayer() == null
                || command.shippingFeePaymentMethod() == null
                || command.grossShippingFee() == null
                || command.grossShippingFee() <= 0
                || command.shippingDiscountAmount() == null
                || command.shippingDiscountAmount() < 0
                || command.payableShippingFee() == null
                || command.payableShippingFee() < 0
                || command.returnFeeAmount() == null
                || command.returnFeeAmount() < 0
                || command.returnFeePayer()
                != ShippingFeePayer.SENDER
                || !BaseConstant.VND_CURRENCY.equals(
                command.currency()
        )
                || command.settledAt() == null) {
            throw new IllegalArgumentException(
                    "Assignment settlement command is invalid"
            );
        }

        requireShippingFeeEquation(command);
        requireOnlinePaymentPayer(command);
    }

    private void requireShippingFeeEquation(
            SettleAssignmentCommand command
    ) {
        long expectedPayable = Math.subtractExact(
                command.grossShippingFee(),
                command.shippingDiscountAmount()
        );

        if (expectedPayable < 0
                || command.payableShippingFee()
                != expectedPayable) {
            throw new IllegalArgumentException(
                    "Shipping fee settlement amounts do not match"
            );
        }
    }

    private void requireOnlinePaymentPayer(
            SettleAssignmentCommand command
    ) {
        if (command.shippingFeePaymentMethod()
                == ShippingFeePaymentMethod.ONLINE
                && command.shippingFeePayer()
                != ShippingFeePayer.SENDER) {
            throw new IllegalArgumentException(
                    "Online shipping fee must be paid by Sender"
            );
        }
    }

    private boolean isPositive(Long value) {
        return value != null && value > 0;
    }
}