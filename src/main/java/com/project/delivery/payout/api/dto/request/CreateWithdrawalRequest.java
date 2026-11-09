package com.project.delivery.payout.api.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateWithdrawalRequest(

        @NotNull
        @Positive
        Long amount
) {
}