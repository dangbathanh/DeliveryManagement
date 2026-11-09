package com.project.delivery.payout.internal.mapper;

import com.project.delivery.payout.api.dto.response.WithdrawalResponse;
import com.project.delivery.payout.internal.entity.Withdrawal;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface WithdrawalMapper {

    @Mapping(
            target = "bankBin",
            source = "destinationBankBin"
    )
    @Mapping(
            target = "maskedAccountNumber",
            source = "destinationMaskedAccountNumber"
    )
    @Mapping(
            target = "accountHolderName",
            source = "destinationAccountName"
    )
    WithdrawalResponse toResponse(Withdrawal withdrawal);
}