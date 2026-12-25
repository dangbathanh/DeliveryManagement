package com.project.delivery.voucher.internal.mapper;

import com.project.delivery.core.constant.VoucherDiscountType;
import com.project.delivery.core.constant.VoucherStatus;
import com.project.delivery.voucher.api.dto.response.VoucherDiscountResponse;
import com.project.delivery.voucher.api.dto.response.VoucherResponse;
import com.project.delivery.voucher.api.dto.response.VoucherSummaryResponse;
import com.project.delivery.voucher.api.dto.response.VoucherUsageLimitResponse;
import com.project.delivery.voucher.internal.entity.Voucher;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VoucherMapperTest {

    private static final Instant STARTS_AT = Instant.parse("2027-01-20T00:00:00Z");
    private static final Instant ENDS_AT = STARTS_AT.plusSeconds(3_600);
    private static final VoucherDiscountResponse DISCOUNT =
            new VoucherDiscountResponse(VoucherDiscountType.PERCENTAGE, 20L, 30_000L);

    private final VoucherMapper mapper = Mappers.getMapper(VoucherMapper.class);
    private final Voucher voucher = Voucher.createDraft(
            "TET2027", "Tet", "Description", VoucherDiscountType.PERCENTAGE, 20L, 30_000L, 20_000L, 1_000L, 1,
            STARTS_AT, ENDS_AT);

    @Test
    void toResponse_groupsDiscountAndUsageLimit() {
        VoucherResponse response = mapper.toResponse(voucher);

        assertEquals(DISCOUNT, response.discount());
        assertEquals(20_000L, response.minimumShippingFee());
        assertEquals(new VoucherUsageLimitResponse(1_000L, 1), response.usageLimit());
    }

    @Test
    void toSummaryResponses_keepsListFields() {
        VoucherSummaryResponse expected = new VoucherSummaryResponse(
                null, "TET2027", "Tet", VoucherStatus.DRAFT, DISCOUNT, 0L, 1_000L, STARTS_AT, ENDS_AT);

        assertEquals(List.of(expected), mapper.toSummaryResponses(List.of(voucher)));
    }
}
