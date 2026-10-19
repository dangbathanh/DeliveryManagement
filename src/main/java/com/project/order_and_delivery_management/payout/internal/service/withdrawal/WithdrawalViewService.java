package com.project.order_and_delivery_management.payout.internal.service.withdrawal;

import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.payout.api.dto.response.WithdrawalResponse;
import com.project.order_and_delivery_management.payout.internal.entity.Withdrawal;
import com.project.order_and_delivery_management.payout.internal.mapper.WithdrawalMapper;
import com.project.order_and_delivery_management.payout.internal.model.WithdrawalQueryCriteria;
import com.project.order_and_delivery_management.payout.internal.repository.WithdrawalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "payout",
        name = "enabled",
        havingValue = "true"
)
public class WithdrawalViewService {

    private final WithdrawalRepository withdrawalRepository;
    private final WithdrawalMapper withdrawalMapper;

    @Transactional(readOnly = true)
    public WithdrawalResponse getOwnedWithdrawal(
            Long withdrawalId,
            Long shipperId
    ) {
        Withdrawal withdrawal = withdrawalRepository
                .findByIdAndShipperId(
                        withdrawalId,
                        shipperId
                )
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.WITHDRAWAL_NOT_FOUND
                ));

        return withdrawalMapper.toResponse(withdrawal);
    }

    @Transactional(readOnly = true)
    public PagedData<WithdrawalResponse> getOwnedWithdrawals(
            Long shipperId,
            int page,
            int size
    ) {
        WithdrawalQueryCriteria criteria =
                WithdrawalQueryCriteria.of(
                        shipperId,
                        page,
                        size
                );

        Page<Withdrawal> withdrawals =
                withdrawalRepository
                        .findByShipperIdOrderByCreatedAtDescIdDesc(
                                shipperId,
                                criteria.pageRequest()
                        );

        return PagedData.<WithdrawalResponse>builder()
                .page(withdrawals.getNumber())
                .size(withdrawals.getSize())
                .totalElements(withdrawals.getTotalElements())
                .totalPages(withdrawals.getTotalPages())
                .content(
                        withdrawals.getContent()
                                .stream()
                                .map(withdrawalMapper::toResponse)
                                .toList()
                )
                .build();
    }
}