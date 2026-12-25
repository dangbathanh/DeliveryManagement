package com.project.delivery.assignment.api.dto.response;

import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.core.constant.ShippingFeePayer;
import com.project.delivery.core.constant.ShippingFeePaymentMethod;
import com.project.delivery.order.api.dto.response.OrderAddressResponse;
import com.project.delivery.order.api.dto.response.OrderDeliveryFailureResponse;
import com.project.delivery.order.api.dto.response.OrderGoodsResponse;

public record ShipperOrderResponse(
        String orderCode,
        OrderStatus status,
        OrderAddressResponse from,
        OrderAddressResponse to,
        OrderGoodsResponse goods,
        long distanceMeters,
        Long goodsCollectionAmount,
        ShipperOrderShippingFee shippingFee,
        ExpectedCashResponse expectedCash,
        String notes,
        OrderDeliveryFailureResponse deliveryFailure
) {

    public record ShipperOrderShippingFee(
            ShippingFeePayer payer,
            ShippingFeePaymentMethod paymentMethod,
            Long payable
    ) {
    }
}
