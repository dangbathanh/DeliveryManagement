package com.project.delivery.payout.internal.mapper;

import com.project.delivery.payout.api.dto.response.CustomerRefundAccountResponse;
import com.project.delivery.payout.internal.entity.CustomerRefundAccount;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CustomerRefundAccountMapper {

    @Mapping(
            target = "accountHolderName",
            source = "providerAccountName"
    )
    CustomerRefundAccountResponse toResponse(
            CustomerRefundAccount account
    );
}