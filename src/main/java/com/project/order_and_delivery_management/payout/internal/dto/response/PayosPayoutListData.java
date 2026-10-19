package com.project.order_and_delivery_management.payout.internal.dto.response;

import java.util.List;

public record PayosPayoutListData(
        List<PayosPayoutData> payouts,
        PayosPayoutPagination pagination
) {
}