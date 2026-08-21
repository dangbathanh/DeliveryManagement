package com.project.order_and_delivery_management.voucher.internal.mapper;

import com.project.order_and_delivery_management.voucher.api.dto.response.AvailableVoucherResponse;
import com.project.order_and_delivery_management.voucher.api.dto.response.VoucherRedemptionResult;
import com.project.order_and_delivery_management.voucher.api.dto.response.VoucherResponse;
import com.project.order_and_delivery_management.voucher.internal.entity.Voucher;
import com.project.order_and_delivery_management.voucher.internal.repository.projection.AvailableVoucherProjection;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface VoucherMapper {

    VoucherResponse toResponse(Voucher voucher);

    List<VoucherResponse> toResponses(List<Voucher> vouchers);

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
                voucher.getDiscountType(),
                voucher.getDiscountValue(),
                voucher.getMaximumDiscountAmount(),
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
        if (grossShippingFee < 0
                || discountAmount < 0
                || discountAmount > grossShippingFee) {
            throw new IllegalArgumentException(
                    "Shipping discount amounts are invalid"
            );
        }

        return grossShippingFee - discountAmount;
    }
}