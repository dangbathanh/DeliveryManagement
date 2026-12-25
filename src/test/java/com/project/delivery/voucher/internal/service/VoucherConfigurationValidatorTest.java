package com.project.delivery.voucher.internal.service;

import com.project.delivery.core.constant.VoucherDiscountType;
import com.project.delivery.voucher.api.dto.request.CreateVoucherRequest;
import com.project.delivery.voucher.api.dto.request.VoucherDiscountRequest;
import com.project.delivery.voucher.api.dto.request.VoucherUsageLimitRequest;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VoucherConfigurationValidatorTest {

    private static final Instant STARTS_AT = Instant.parse("2027-01-20T00:00:00Z");

    private final VoucherConfigurationValidator validator = new VoucherConfigurationValidator();

    @Test
    void isValid_checksDiscountByType() {
        assertTrue(validator.isValid(request(discount(VoucherDiscountType.PERCENTAGE, 20L, 30_000L), 10L, 1)));
        assertFalse(validator.isValid(request(discount(VoucherDiscountType.PERCENTAGE, 20L, null), 10L, 1)));
        assertFalse(validator.isValid(request(discount(VoucherDiscountType.PERCENTAGE, 101L, 30_000L), 10L, 1)));
        assertTrue(validator.isValid(request(discount(VoucherDiscountType.FIXED_AMOUNT, 5_000L, null), 10L, 1)));
        assertFalse(validator.isValid(request(discount(VoucherDiscountType.FIXED_AMOUNT, 5_000L, 5_000L), 10L, 1)));
    }

    @Test
    void isValid_checksUsageLimit() {
        VoucherDiscountRequest discount = discount(VoucherDiscountType.FIXED_AMOUNT, 5_000L, null);

        assertTrue(validator.isValid(request(discount, 2L, 2)));
        assertFalse(validator.isValid(request(discount, 1L, 2)));
        assertFalse(validator.isValid(request(null, 1L, 1)));
    }

    @Test
    void request_validatesNestedGroups() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            assertEquals(0, factory.getValidator().validate(
                    request(discount(VoucherDiscountType.FIXED_AMOUNT, 5_000L, null), 10L, 1)).size());
            assertEquals(4, factory.getValidator().validate(
                    request(discount(null, 0L, null), null, 0)).size());
        }
    }

    private static VoucherDiscountRequest discount(VoucherDiscountType type, Long value, Long maxAmount) {
        return new VoucherDiscountRequest(type, value, maxAmount);
    }

    private static CreateVoucherRequest request(VoucherDiscountRequest discount, Long total, Integer perCustomer) {
        return new CreateVoucherRequest(
                "TET2027",
                "Tet",
                null,
                discount,
                20_000L,
                new VoucherUsageLimitRequest(total, perCustomer),
                STARTS_AT,
                STARTS_AT.plusSeconds(3_600)
        );
    }
}
