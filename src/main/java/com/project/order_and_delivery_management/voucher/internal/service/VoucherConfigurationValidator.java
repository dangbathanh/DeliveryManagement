package com.project.order_and_delivery_management.voucher.internal.service;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.VoucherDiscountType;
import com.project.order_and_delivery_management.voucher.api.dto.request.UpsertVoucherRequest;
import com.project.order_and_delivery_management.voucher.internal.entity.Voucher;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class VoucherConfigurationValidator {

    private static final String CODE_PATTERN =
            "[A-Za-z0-9_-]+";

    public boolean isValid(
            UpsertVoucherRequest request
    ) {
        if (request == null
                || request.code() == null
                || request.name() == null
                || request.discountType() == null
                || request.discountValue() == null
                || request.minimumGrossShippingFee() == null
                || request.totalUsageLimit() == null
                || request.perCustomerUsageLimit() == null
                || request.startsAt() == null
                || request.endsAt() == null) {
            return false;
        }

        return isValidText(request)
                && isValidDiscount(
                request.discountType(),
                request.discountValue(),
                request.maximumDiscountAmount()
        )
                && isValidUsageConfiguration(
                request.minimumGrossShippingFee(),
                request.totalUsageLimit(),
                request.perCustomerUsageLimit()
        )
                && request.startsAt().isBefore(
                request.endsAt()
        );
    }

    public boolean isValidForActivation(
            Voucher voucher,
            Instant now
    ) {
        if (voucher == null || now == null) {
            return false;
        }

        return isValidDiscount(
                voucher.getDiscountType(),
                voucher.getDiscountValue(),
                voucher.getMaximumDiscountAmount()
        )
                && isValidUsageConfiguration(
                voucher.getMinimumGrossShippingFee(),
                voucher.getTotalUsageLimit(),
                voucher.getPerCustomerUsageLimit()
        )
                && voucher.getStartsAt() != null
                && voucher.getEndsAt() != null
                && voucher.getStartsAt().isBefore(
                voucher.getEndsAt()
        )
                && now.isBefore(voucher.getEndsAt());
    }

    private boolean isValidText(
            UpsertVoucherRequest request
    ) {
        String code = request.code().trim();
        String name = request.name().trim();

        return !code.isEmpty()
                && code.length()
                <= BaseConstant.VOUCHER_CODE_MAX_LENGTH
                && code.matches(CODE_PATTERN)
                && !name.isEmpty()
                && name.length()
                <= BaseConstant.VOUCHER_NAME_MAX_LENGTH
                && (
                request.description() == null
                        || request.description().trim().length()
                        <= BaseConstant.VOUCHER_DESCRIPTION_MAX_LENGTH
        );
    }

    private boolean isValidDiscount(
            VoucherDiscountType discountType,
            long discountValue,
            Long maximumDiscountAmount
    ) {
        if (discountValue <= 0
                || discountValue
                > BaseConstant.VOUCHER_MAX_AMOUNT_VND) {
            return false;
        }

        if (discountType
                == VoucherDiscountType.FIXED_AMOUNT) {
            return maximumDiscountAmount == null;
        }

        return discountValue
                <= BaseConstant.VOUCHER_PERCENTAGE_MAX
                && maximumDiscountAmount != null
                && maximumDiscountAmount > 0
                && maximumDiscountAmount
                <= BaseConstant.VOUCHER_MAX_AMOUNT_VND;
    }

    private boolean isValidUsageConfiguration(
            long minimumGrossShippingFee,
            long totalUsageLimit,
            int perCustomerUsageLimit
    ) {
        return minimumGrossShippingFee >= 0
                && minimumGrossShippingFee
                <= BaseConstant.VOUCHER_MAX_AMOUNT_VND
                && totalUsageLimit > 0
                && totalUsageLimit
                <= BaseConstant.VOUCHER_MAX_TOTAL_USAGE
                && perCustomerUsageLimit > 0
                && perCustomerUsageLimit
                <= BaseConstant.VOUCHER_MAX_PER_CUSTOMER_USAGE
                && perCustomerUsageLimit <= totalUsageLimit;
    }
}