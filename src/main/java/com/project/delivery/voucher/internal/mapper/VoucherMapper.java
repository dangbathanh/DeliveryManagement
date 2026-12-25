package com.project.delivery.voucher.internal.mapper;

import com.project.delivery.voucher.api.dto.response.AvailableVoucherResponse;
import com.project.delivery.voucher.api.dto.response.VoucherDiscountResponse;
import com.project.delivery.voucher.api.dto.response.VoucherRedemptionResult;
import com.project.delivery.voucher.api.dto.response.VoucherResponse;
import com.project.delivery.voucher.api.dto.response.VoucherSummaryResponse;
import com.project.delivery.voucher.api.dto.response.VoucherUsageLimitResponse;
import com.project.delivery.voucher.internal.entity.Voucher;
import com.project.delivery.voucher.internal.repository.projection.AvailableVoucherProjection;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;

@Mapper(componentModel = "spring")
public interface VoucherMapper {

    @Mapping(target = "discount", source = "voucher", qualifiedByName = "toDiscount")
    @Mapping(target = "minimumShippingFee", source = "minimumGrossShippingFee")
    @Mapping(target = "usageLimit", source = "voucher", qualifiedByName = "toUsageLimit")
    VoucherResponse toResponse(Voucher voucher);

    @Mapping(target = "discount", source = "voucher", qualifiedByName = "toDiscount")
    VoucherSummaryResponse toSummaryResponse(Voucher voucher);

    List<VoucherSummaryResponse> toSummaryResponses(List<Voucher> vouchers);

    @Named("toDiscount")
    @Mapping(target = "type", source = "discountType")
    @Mapping(target = "value", source = "discountValue")
    @Mapping(target = "maxAmount", source = "maximumDiscountAmount")
    VoucherDiscountResponse toDiscount(Voucher voucher);

    @Named("toUsageLimit")
    @Mapping(target = "total", source = "totalUsageLimit")
    @Mapping(target = "perCustomer", source = "perCustomerUsageLimit")
    VoucherUsageLimitResponse toUsageLimit(Voucher voucher);

    default AvailableVoucherResponse toAvailableResponse(
            AvailableVoucherProjection projection,
            long grossShippingFee
    ) {
        if (projection == null) {
            return null;
        }

        Voucher voucher = projection.voucher();
        long discountAmount =
                projection.estimatedDiscountAmount();

        return new AvailableVoucherResponse(
                voucher.getId(),
                voucher.getCode(),
                voucher.getName(),
                voucher.getDescription(),
                toDiscount(voucher),
                voucher.getMinimumGrossShippingFee(),
                voucher.getStartsAt(),
                voucher.getEndsAt(),
                discountAmount,
                calculatePayableShippingFee(
                        grossShippingFee,
                        discountAmount
                )
        );
    }

    default List<AvailableVoucherResponse>
    toAvailableResponses(
            List<AvailableVoucherProjection> projections,
            long grossShippingFee
    ) {
        if (projections == null || projections.isEmpty()) {
            return List.of();
        }

        return projections.stream()
                .map(projection -> toAvailableResponse(
                        projection,
                        grossShippingFee
                ))
                .toList();
    }

    default VoucherRedemptionResult toRedemptionResult(
            Voucher voucher,
            long grossShippingFee,
            long discountAmount
    ) {
        if (voucher == null) {
            return null;
        }

        return new VoucherRedemptionResult(
                voucher.getId(),
                voucher.getCode(),
                voucher.getDiscountType(),
                voucher.getDiscountValue(),
                voucher.getMaximumDiscountAmount(),
                voucher.getMinimumGrossShippingFee(),
                discountAmount,
                calculatePayableShippingFee(
                        grossShippingFee,
                        discountAmount
                )
        );
    }

    default long calculatePayableShippingFee(
            long grossShippingFee,
            long discountAmount
    ) {
        if (discountAmount < 0
                || discountAmount > grossShippingFee) {
            throw new IllegalArgumentException(
                    "Shipping discount amounts are invalid"
            );
        }

        return grossShippingFee - discountAmount;
    }
}