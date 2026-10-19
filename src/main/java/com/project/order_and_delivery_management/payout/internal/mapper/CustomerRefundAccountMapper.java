package com.project.order_and_delivery_management.payout.internal.mapper;

import com.project.order_and_delivery_management.payout.api.dto.response.CustomerRefundAccountResponse;
import com.project.order_and_delivery_management.payout.internal.entity.CustomerRefundAccount;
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