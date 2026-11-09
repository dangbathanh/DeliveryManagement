package com.project.delivery.payout.internal.mapper;

import com.project.delivery.payout.api.dto.response.PayoutAccountResponse;
import com.project.delivery.payout.internal.entity.PayoutAccount;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PayoutAccountMapper {

    @Mapping(
            target = "accountHolderName",
            source = "providerAccountName"
    )
    PayoutAccountResponse toResponse(PayoutAccount account);
}