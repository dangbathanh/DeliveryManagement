package com.project.delivery.payout.internal.dto.response;

import java.util.List;

public record PayosPayoutListData(
        List<PayosPayoutData> payouts,
        PayosPayoutPagination pagination
) {
}