package com.project.delivery.voucher.internal.service.impl;

import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.constant.VoucherDiscountType;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.voucher.api.dto.request.UpdateVoucherRequest;
import com.project.delivery.voucher.api.dto.request.VoucherDiscountRequest;
import com.project.delivery.voucher.api.dto.request.VoucherUsageLimitRequest;
import com.project.delivery.voucher.internal.entity.Voucher;
import com.project.delivery.voucher.internal.mapper.VoucherMapper;
import com.project.delivery.voucher.internal.repository.VoucherRepository;
import com.project.delivery.voucher.internal.service.VoucherConfigurationValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminVoucherServiceImplTest {

    private static final Long VOUCHER_ID = 1L;
    private static final Long ADMIN_ID = 2L;
    private static final Instant STARTS_AT = Instant.parse("2027-01-20T00:00:00Z");
    private static final Instant ENDS_AT = STARTS_AT.plusSeconds(3_600);

    private final VoucherRepository voucherRepository = mock();
    private final AdminVoucherServiceImpl service = new AdminVoucherServiceImpl(
            voucherRepository, Mappers.getMapper(VoucherMapper.class), new VoucherConfigurationValidator());

    private Voucher voucher;

    @BeforeEach
    void setUp() {
        voucher = Voucher.createDraft(
                "OLD", "Old", null, VoucherDiscountType.PERCENTAGE, 20L, 30_000L, 0L, 10L, 1, STARTS_AT, ENDS_AT);
        ReflectionTestUtils.setField(voucher, "lockVersion", 3L);
        when(voucherRepository.findById(VOUCHER_ID)).thenReturn(Optional.of(voucher));
    }

    @Test
    void updateVoucher_withCurrentVersion_readsNestedRequest() {
        service.updateVoucher(VOUCHER_ID, ADMIN_ID, request(3L));

        assertEquals("NEW", voucher.getCode());
        assertEquals(VoucherDiscountType.FIXED_AMOUNT, voucher.getDiscountType());
        assertEquals(5_000L, voucher.getDiscountValue());
        assertNull(voucher.getMaximumDiscountAmount());
        assertEquals(20_000L, voucher.getMinimumGrossShippingFee());
        assertEquals(100L, voucher.getTotalUsageLimit());
        assertEquals(2, voucher.getPerCustomerUsageLimit());
    }

    @Test
    void updateVoucher_withStaleVersion_isRejected() {
        BusinessException error = assertThrows(BusinessException.class, () -> service.updateVoucher(
                VOUCHER_ID, ADMIN_ID, request(2L)));

        assertEquals(ErrorCode.VOUCHER_VERSION_CONFLICT, error.getCode());
        assertEquals("OLD", voucher.getCode());
    }

    private static UpdateVoucherRequest request(Long lockVersion) {
        return new UpdateVoucherRequest(
                "new",
                "New",
                null,
                new VoucherDiscountRequest(VoucherDiscountType.FIXED_AMOUNT, 5_000L, null),
                20_000L,
                new VoucherUsageLimitRequest(100L, 2),
                STARTS_AT,
                ENDS_AT,
                lockVersion
        );
    }
}
