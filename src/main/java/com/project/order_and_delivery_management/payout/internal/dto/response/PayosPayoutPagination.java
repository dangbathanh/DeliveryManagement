package com.project.order_and_delivery_management.payout.internal.dto.response;

public record PayosPayoutPagination(
        Long total,
        Integer limit,
        Integer offset,
        Integer count,
        Boolean hasMore
) {
}