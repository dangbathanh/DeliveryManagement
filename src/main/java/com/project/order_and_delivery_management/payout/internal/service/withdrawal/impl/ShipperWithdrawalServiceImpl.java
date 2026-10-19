package com.project.order_and_delivery_management.payout.internal.service.withdrawal.impl;

import com.project.order_and_delivery_management.core.exception.PayoutProviderException;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.payout.api.dto.response.WithdrawalResponse;
import com.project.order_and_delivery_management.payout.api.service.ShipperWithdrawalService;
import com.project.order_and_delivery_management.payout.internal.client.PayosPayoutClient;
import com.project.order_and_delivery_management.payout.internal.model.PayosPayoutResult;
import com.project.order_and_delivery_management.payout.internal.model.PayosPayoutSubmission;
import com.project.order_and_delivery_management.payout.internal.model.WithdrawalReservationResult;
import com.project.order_and_delivery_management.payout.internal.service.payoutaccount.PayoutAccountNameRecorder;
import com.project.order_and_delivery_management.payout.internal.service.withdrawal.WithdrawalFinalizationTransactionalService;
import com.project.order_and_delivery_management.payout.internal.service.withdrawal.WithdrawalReservationTransactionalService;
import com.project.order_and_delivery_management.payout.internal.service.withdrawal.WithdrawalSubmissionService;
import com.project.order_and_delivery_management.payout.internal.service.withdrawal.WithdrawalViewService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "payout",
        name = "enabled",
        havingValue = "true"
)
public class ShipperWithdrawalServiceImpl
        implements ShipperWithdrawalService {

    private final WithdrawalReservationTransactionalService
            reservationService;
    private final WithdrawalSubmissionService submissionService;
    private final PayosPayoutClient payoutClient;
    private final WithdrawalFinalizationTransactionalService
            finalizationService;
    private final WithdrawalViewService viewService;
    private final PayoutAccountNameRecorder
            payoutAccountNameRecorder;

    @Override
    public WithdrawalResponse createWithdrawal(
            Long shipperId,
            Long amount,
            String idempotencyKey
    ) {
        WithdrawalReservationResult reservation =
                reservationService.reserve(
                        shipperId,
                        amount,
                        idempotencyKey
                );

        if (reservation.replayed()) {
            return viewService.getOwnedWithdrawal(
                    reservation.withdrawalId(),
                    shipperId
            );
        }

        PayosPayoutSubmission submission =
                submissionService.load(
                        reservation.withdrawalId()
                );

        try {
            /*
             * Provider HTTP luôn ở ngoài database transaction.
             */
            PayosPayoutResult providerResult =
                    payoutClient.createPayout(submission);

            finalizationService.applyProviderResult(
                    reservation.withdrawalId(),
                    providerResult
            );
            recordProviderAccountNameBestEffort(
                    reservation.withdrawalId(),
                    providerResult.accountName()
            );
        } catch (PayoutProviderException exception) {
            if (exception.isOutcomeUncertain()) {
                finalizationService.markSubmissionUnknown(
                        reservation.withdrawalId()
                );

                log.warn(
                        "Payout submission outcome is uncertain"
                                + " withdrawalId={}",
                        reservation.withdrawalId()
                );
            } else {
                finalizationService.markSubmissionRejected(
                        reservation.withdrawalId()
                );

                log.info(
                        "Payout submission was rejected"
                                + " withdrawalId={}",
                        reservation.withdrawalId()
                );
            }
        }

        return viewService.getOwnedWithdrawal(
                reservation.withdrawalId(),
                shipperId
        );
    }

    @Override
    public WithdrawalResponse getWithdrawal(
            Long shipperId,
            Long withdrawalId
    ) {
        return viewService.getOwnedWithdrawal(
                withdrawalId,
                shipperId
        );
    }

    @Override
    public PagedData<WithdrawalResponse> getWithdrawals(
            Long shipperId,
            int page,
            int size
    ) {
        return viewService.getOwnedWithdrawals(
                shipperId,
                page,
                size
        );
    }

    private void recordProviderAccountNameBestEffort(
            Long withdrawalId,
            String accountName
    ) {
        try {
            payoutAccountNameRecorder.recordIfCurrent(
                    withdrawalId,
                    accountName
            );
        } catch (RuntimeException exception) {
            /*
             * Lỗi đồng bộ tên không được làm request báo thất bại
             * sau khi Withdrawal/Wallet đã cập nhật thành công.
             */
            log.warn(
                    "Could not record provider payout account name"
                            + " withdrawalId={}",
                    withdrawalId,
                    exception
            );
        }
    }

}