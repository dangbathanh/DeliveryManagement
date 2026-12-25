package com.project.delivery.voucher.api.dto.request;

import java.time.Instant;

public interface VoucherDefinitionRequest {

    String code();

    String name();

    String description();

    VoucherDiscountRequest discount();

    Long minimumShippingFee();

    VoucherUsageLimitRequest usageLimit();

    Instant startsAt();

    Instant endsAt();
}
