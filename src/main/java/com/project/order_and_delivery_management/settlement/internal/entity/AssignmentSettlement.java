package com.project.order_and_delivery_management.settlement.internal.entity;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.OrderOutcomeType;
import com.project.order_and_delivery_management.core.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "assignment_settlements")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@SQLRestriction("is_deleted = false")
public class AssignmentSettlement extends BaseEntity {

    @Column(name = "assignment_id", nullable = false)
    private Long assignmentId;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "shipper_id", nullable = false)
    private Long shipperId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderOutcomeType outcome;

    @Column(name = "outbound_earning_amount", nullable = false)
    private Long outboundEarningAmount;

    @Column(name = "return_earning_amount", nullable = false)
    private Long returnEarningAmount;

    @Column(name = "gross_earning_amount", nullable = false)
    private Long grossEarningAmount;

    @Column(name = "cash_shipping_fee_amount", nullable = false)
    private Long cashShippingFeeAmount;

    @Column(name = "cash_return_fee_amount", nullable = false)
    private Long cashReturnFeeAmount;

    @Column(name = "online_shipping_fee_amount", nullable = false)
    private Long onlineShippingFeeAmount;

    @Column(name = "voucher_subsidy_amount", nullable = false)
    private Long voucherSubsidyAmount;

    @Column(name = "wallet_credit_amount", nullable = false)
    private Long walletCreditAmount;

    @Column(name = "outbound_commission_amount", nullable = false)
    private Long outboundCommissionAmount;

    @Column(name = "return_commission_amount", nullable = false)
    private Long returnCommissionAmount;

    @Column(name = "net_earning_amount", nullable = false)
    private Long netEarningAmount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "settled_at", nullable = false)
    private Instant settledAt;

    public static AssignmentSettlement create(
            Long assignmentId,
            Long orderId,
            Long shipperId,
            OrderOutcomeType outcome,
            Long outboundEarningAmount,
            Long returnEarningAmount,
            Long grossEarningAmount,
            Long cashShippingFeeAmount,
            Long cashReturnFeeAmount,
            Long onlineShippingFeeAmount,
            Long voucherSubsidyAmount,
            Long walletCreditAmount,
            Long outboundCommissionAmount,
            Long returnCommissionAmount,
            Long netEarningAmount,
            String currency,
            Instant settledAt
    ) {
        AssignmentSettlement settlement =
                new AssignmentSettlement();

        settlement.assignmentId = assignmentId;
        settlement.orderId = orderId;
        settlement.shipperId = shipperId;
        settlement.outcome = outcome;
        settlement.outboundEarningAmount =
                outboundEarningAmount;
        settlement.returnEarningAmount =
                returnEarningAmount;
        settlement.grossEarningAmount =
                grossEarningAmount;
        settlement.cashShippingFeeAmount =
                cashShippingFeeAmount;
        settlement.cashReturnFeeAmount =
                cashReturnFeeAmount;
        settlement.onlineShippingFeeAmount =
                onlineShippingFeeAmount;
        settlement.voucherSubsidyAmount =
                voucherSubsidyAmount;
        settlement.walletCreditAmount =
                walletCreditAmount;
        settlement.outboundCommissionAmount =
                outboundCommissionAmount;
        settlement.returnCommissionAmount =
                returnCommissionAmount;
        settlement.netEarningAmount =
                netEarningAmount;
        settlement.currency = currency;
        settlement.settledAt = settledAt;

        settlement.requireValid();
        return settlement;
    }

    public void requireSame(
            AssignmentSettlement other
    ) {
        if (other == null || !sameData(other)) {
            throw new IllegalStateException(
                    "Assignment settlement replay does not match stored settlement"
            );
        }
    }

    public void requireValid() {
        requirePositiveId(assignmentId, "Assignment ID");
        requirePositiveId(orderId, "Order ID");
        requirePositiveId(shipperId, "Shipper ID");

        if (outcome == null || settledAt == null) {
            throw new IllegalStateException(
                    "Assignment settlement lifecycle is incomplete"
            );
        }

        if (!BaseConstant.VND_CURRENCY.equals(currency)) {
            throw new IllegalStateException(
                    "Assignment settlement currency must be VND"
            );
        }

        requireNonNegativeAmounts();
        requireAmountEquations();
        requireOutcomeAmounts();
    }

    private boolean sameData(
            AssignmentSettlement other
    ) {
        return Objects.equals(
                assignmentId,
                other.assignmentId
        )
                && Objects.equals(orderId, other.orderId)
                && Objects.equals(
                shipperId,
                other.shipperId
        )
                && outcome == other.outcome
                && Objects.equals(
                outboundEarningAmount,
                other.outboundEarningAmount
        )
                && Objects.equals(
                returnEarningAmount,
                other.returnEarningAmount
        )
                && Objects.equals(
                grossEarningAmount,
                other.grossEarningAmount
        )
                && Objects.equals(
                cashShippingFeeAmount,
                other.cashShippingFeeAmount
        )
                && Objects.equals(
                cashReturnFeeAmount,
                other.cashReturnFeeAmount
        )
                && Objects.equals(
                onlineShippingFeeAmount,
                other.onlineShippingFeeAmount
        )
                && Objects.equals(
                voucherSubsidyAmount,
                other.voucherSubsidyAmount
        )
                && Objects.equals(
                walletCreditAmount,
                other.walletCreditAmount
        )
                && Objects.equals(
                outboundCommissionAmount,
                other.outboundCommissionAmount
        )
                && Objects.equals(
                returnCommissionAmount,
                other.returnCommissionAmount
        )
                && Objects.equals(
                netEarningAmount,
                other.netEarningAmount
        )
                && Objects.equals(currency, other.currency)
                && Objects.equals(
                settledAt,
                other.settledAt
        );
    }

    private void requireNonNegativeAmounts() {
        requireNonNegative(
                outboundEarningAmount,
                "Outbound earning"
        );
        requireNonNegative(
                returnEarningAmount,
                "Return earning"
        );
        requireNonNegative(
                grossEarningAmount,
                "Gross earning"
        );
        requireNonNegative(
                cashShippingFeeAmount,
                "Cash shipping fee"
        );
        requireNonNegative(
                cashReturnFeeAmount,
                "Cash return fee"
        );
        requireNonNegative(
                onlineShippingFeeAmount,
                "Online shipping fee"
        );
        requireNonNegative(
                voucherSubsidyAmount,
                "Voucher subsidy"
        );
        requireNonNegative(
                walletCreditAmount,
                "Wallet credit"
        );
        requireNonNegative(
                outboundCommissionAmount,
                "Outbound commission"
        );
        requireNonNegative(
                returnCommissionAmount,
                "Return commission"
        );
        requireNonNegative(
                netEarningAmount,
                "Net earning"
        );
    }

    private void requireAmountEquations() {
        long expectedOutboundEarning = Math.addExact(
                Math.addExact(
                        cashShippingFeeAmount,
                        onlineShippingFeeAmount
                ),
                voucherSubsidyAmount
        );

        if (outboundEarningAmount
                != expectedOutboundEarning) {
            throw new IllegalStateException(
                    "Outbound earning sources do not match"
            );
        }

        if (!Objects.equals(
                returnEarningAmount,
                cashReturnFeeAmount
        )) {
            throw new IllegalStateException(
                    "Return earning source does not match"
            );
        }

        long expectedGrossEarning = Math.addExact(
                outboundEarningAmount,
                returnEarningAmount
        );

        if (grossEarningAmount
                != expectedGrossEarning) {
            throw new IllegalStateException(
                    "Gross earning does not match"
            );
        }

        long expectedWalletCredit = Math.addExact(
                onlineShippingFeeAmount,
                voucherSubsidyAmount
        );

        if (walletCreditAmount
                != expectedWalletCredit) {
            throw new IllegalStateException(
                    "Wallet credit sources do not match"
            );
        }

        long totalCommission = Math.addExact(
                outboundCommissionAmount,
                returnCommissionAmount
        );

        long expectedNetEarning = Math.subtractExact(
                grossEarningAmount,
                totalCommission
        );

        if (netEarningAmount != expectedNetEarning) {
            throw new IllegalStateException(
                    "Net earning does not match"
            );
        }
    }

    private void requireOutcomeAmounts() {
        if (outcome == OrderOutcomeType.DELIVERY
                && (returnEarningAmount != 0
                || cashReturnFeeAmount != 0)) {
            throw new IllegalStateException(
                    "Delivered settlement contains return earning"
            );
        }

        if (returnCommissionAmount != 0) {
            throw new IllegalStateException(
                    "Return fee is not commissionable in MVP"
            );
        }

        if (outboundEarningAmount <= 0
                || outboundCommissionAmount <= 0
                || outboundCommissionAmount
                > outboundEarningAmount) {
            throw new IllegalStateException(
                    "Outbound settlement amounts are invalid"
            );
        }
    }

    private static void requireNonNegative(
            Long amount,
            String fieldName
    ) {
        if (amount == null || amount < 0) {
            throw new IllegalStateException(
                    fieldName + " must not be negative"
            );
        }
    }

    private static void requirePositiveId(
            Long id,
            String fieldName
    ) {
        if (id == null || id <= 0) {
            throw new IllegalStateException(
                    fieldName + " must be greater than zero"
            );
        }
    }
}