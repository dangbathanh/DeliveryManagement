package com.project.order_and_delivery_management.payout.internal.mapper;

import com.project.order_and_delivery_management.payout.api.dto.response.PayoutAccountResponse;
import com.project.order_and_delivery_management.payout.internal.entity.PayoutAccount;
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