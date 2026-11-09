package com.project.delivery.payout.internal.dto.response;

public record PayosPayoutPagination(
        Long total,
        Integer limit,
        Integer offset,
        Integer count,
        Boolean hasMore
) {
}