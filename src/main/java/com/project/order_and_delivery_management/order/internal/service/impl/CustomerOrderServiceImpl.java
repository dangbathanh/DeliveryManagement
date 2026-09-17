package com.project.order_and_delivery_management.order.internal.service.impl;

import com.project.order_and_delivery_management.assignment.api.dto.response.OrderMatchingView;
import com.project.order_and_delivery_management.core.constant.*;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.order.api.dto.request.CreateCustomerOrderRequest;
import com.project.order_and_delivery_management.order.api.dto.request.AcceptedPricingPreviewRequest;
import com.project.order_and_delivery_management.order.api.dto.request.PreviewCustomerOrderPricingRequest;
import com.project.order_and_delivery_management.order.api.dto.response.CustomerOrderPricingPreviewResponse;
import com.project.order_and_delivery_management.order.api.dto.response.CustomerOrderSummaryResponse;
import com.project.order_and_delivery_management.order.api.dto.response.OrderOutcomeVerificationResponse;
import com.project.order_and_delivery_management.order.api.dto.response.OrderResponse;
import com.project.order_and_delivery_management.order.api.service.CustomerOrderService;
import com.project.order_and_delivery_management.order.internal.entity.Order;
import com.project.order_and_delivery_management.order.internal.mapper.OrderMapper;
import com.project.order_and_delivery_management.order.internal.model.OrderQueryCriteria;
import com.project.order_and_delivery_management.order.internal.repository.OrderRepository;
import com.project.order_and_delivery_management.order.internal.repository.OrderSpecifications;
import com.project.order_and_delivery_management.order.internal.service.OrderCancellationTransactionalService;
import com.project.order_and_delivery_management.order.internal.service.OrderCreationTransactionalService;
import com.project.order_and_delivery_management.order.internal.service.OrderMatchingViewResolver;
import com.project.order_and_delivery_management.order.internal.service.OrderOutcomeVerificationTransactionalService;
import com.project.order_and_delivery_management.pricing.api.dto.request.ShippingPricingRequest;
import com.project.order_and_delivery_management.pricing.api.dto.response.ShippingQuote;
import com.project.order_and_delivery_management.pricing.api.service.ShippingPricingService;
import com.project.order_and_delivery_management.routing.api.dto.RouteCalculationResult;
import com.project.order_and_delivery_management.routing.api.dto.request.RouteCalculationRequest;
import com.project.order_and_delivery_management.routing.api.model.RoutePoint;
import com.project.order_and_delivery_management.routing.api.service.RouteCalculationService;
import com.project.order_and_delivery_management.user.api.dto.response.CustomerOrderCreationContext;
import com.project.order_and_delivery_management.user.api.service.CustomerAccountLookupService;
import com.project.order_and_delivery_management.user.api.service.CustomerOrderCreationContextService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class CustomerOrderServiceImpl implements CustomerOrderService {

    private final CustomerOrderCreationContextService creationContextService;
    private final RouteCalculationService routeCalculationService;
    private final OrderCreationTransactionalService transactionalService;
    private final ShippingPricingService shippingPricingService;
    private final OrderRepository orderRepository;
    private final OrderMatchingViewResolver matchingViewResolver;
    private final OrderMapper orderMapper;
    private final CustomerAccountLookupService customerAccountLookupService;
    private final OrderCancellationTransactionalService cancellationService;
    private final OrderOutcomeVerificationTransactionalService outcomeVerificationService;


    @Override
    @Transactional(propagation = Propagation.NEVER)
    public OrderResponse createOrder(
            Long customerId,
            CreateCustomerOrderRequest request
    ) {

        validateGoodsCollectionAmount(request);
        validateShippingFeeSelection(request);

        PreparedOrderPricingPreview prepared = preparePricingPreview(
                customerId,
                new PreviewCustomerOrderPricingRequest(
                        request.pickupAddressId(),
                        request.goodsType(),
                        request.goodsWeightTier(),
                        request.deliveryProvinceCode(),
                        request.deliveryLatitude(),
                        request.deliveryLongitude()
                )
        );

        requireAcceptedPricingPreview(request.acceptedPricingPreview(), prepared.quote());

        Long receiverCustomerId = customerAccountLookupService
                .findCustomerIdByPhoneNumber(request.receiverPhone())
                .orElse(null);

        return transactionalService.create(
                request,
                prepared.context(),
                prepared.route(),
                prepared.quote(),
                receiverCustomerId
        );
    }

    @Override
    @Transactional(propagation = Propagation.NEVER)
    public CustomerOrderPricingPreviewResponse previewOrder(
            Long customerId,
            PreviewCustomerOrderPricingRequest request
    ) {
        PreparedOrderPricingPreview prepared = preparePricingPreview(customerId, request);
        ShippingQuote quote = prepared.quote();

        return new CustomerOrderPricingPreviewResponse(
                prepared.routeScope(),
                prepared.route().distanceMeters(),
                prepared.route().durationSeconds(),
                quote.rateCardId(),
                quote.rateCardCode(),
                quote.rateCardVersion(),
                quote.currency(),
                quote.grossShippingFee(),
                quote.returnFeeAmount(),
                quote.returnFeeRatePercent(),
                quote.returnFeePayer()
        );
    }

    private PreparedOrderPricingPreview preparePricingPreview(
            Long customerId,
            PreviewCustomerOrderPricingRequest request
    ) {
        validateCustomerId(customerId);

        if (request == null
                || request.pickupAddressId() == null
                || request.pickupAddressId() <= 0
                || request.goodsType() == null
                || request.goodsWeightTier() == null
                || request.deliveryProvinceCode() == null
                || !request.deliveryProvinceCode().matches("\\d{2}")
                || request.deliveryLatitude() == null
                || request.deliveryLongitude() == null) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }

        CustomerOrderCreationContext context =
                creationContextService.getCreationContext(
                        customerId,
                        request.pickupAddressId()
                );

        RouteCalculationResult route = routeCalculationService.calculate(
                new RouteCalculationRequest(
                        new RoutePoint(
                                context.pickupLatitude(),
                                context.pickupLongitude()
                        ),
                        new RoutePoint(
                                request.deliveryLatitude(),
                                request.deliveryLongitude()
                        ),
                        RoutingTravelMode.TWO_WHEELER
                )
        );

        RouteScope routeScope = RouteScope.fromProvinceCodes(
                context.pickupProvinceCode(),
                request.deliveryProvinceCode()
        );

        ShippingQuote quote = shippingPricingService.calculate(
                new ShippingPricingRequest(
                        route.distanceMeters(),
                        routeScope,
                        request.goodsType(),
                        request.goodsWeightTier()
                )
        );

        return new PreparedOrderPricingPreview(context, route, routeScope, quote);
    }

    private void requireAcceptedPricingPreview(
            AcceptedPricingPreviewRequest accepted,
            ShippingQuote calculated
    ) {
        if (accepted == null
                || accepted.grossShippingFee() == null
                || accepted.returnFeeAmount() == null
                || accepted.returnFeeRatePercent() == null
                || accepted.returnFeePayer() == null
                || accepted.currency() == null) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }

        boolean matches =
                accepted.grossShippingFee().longValue()
                        == calculated.grossShippingFee()
                && accepted.returnFeeAmount().longValue()
                        == calculated.returnFeeAmount()
                && accepted.returnFeeRatePercent().intValue()
                        == calculated.returnFeeRatePercent()
                && accepted.returnFeePayer() == calculated.returnFeePayer()
                && Objects.equals(
                        accepted.currency(),
                        calculated.currency()
                );

        if (!matches) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.ORDER_PRICING_PREVIEW_CHANGED
            );
        }
    }

    private record PreparedOrderPricingPreview(
            CustomerOrderCreationContext context,
            RouteCalculationResult route,
            RouteScope routeScope,
            ShippingQuote quote
    ) {
    }

    @Override
    @Transactional(readOnly = true)
    public PagedData<CustomerOrderSummaryResponse> getOrders(
            Long customerId,
            OrderStatus status,
            String orderCode,
            Instant createdFrom,
            Instant createdTo,
            int page,
            int size
    ) {
        validateCustomerId(customerId);

        OrderQueryCriteria criteria = OrderQueryCriteria.of(
                status,
                orderCode,
                createdFrom,
                createdTo,
                page,
                size
        );

        Page<Order> orders = orderRepository.findAll(
                OrderSpecifications.forOwner(
                        customerId,
                        criteria
                ),
                criteria.pageRequest()
        );

        List<Order> content = orders.getContent();

        Map<Long, OrderMatchingView> matchingViews =
                matchingViewResolver.resolveAll(content);

        List<CustomerOrderSummaryResponse> responses =
                content.stream()
                        .map(order -> orderMapper.toSummaryResponse(
                                order,
                                matchingViews.get(order.getId())
                        ))
                        .toList();

        return PagedData.<CustomerOrderSummaryResponse>builder()
                .page(orders.getNumber())
                .size(orders.getSize())
                .totalElements(orders.getTotalElements())
                .totalPages(orders.getTotalPages())
                .content(responses)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrder(
            Long customerId,
            Long orderId
    ) {
        validateCustomerId(customerId);
        validateOrderId(orderId);

        Order order = orderRepository
                .findByIdAndCustomerId(orderId, customerId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.ORDER_NOT_FOUND
                ));

        return orderMapper.toResponse(
                order,
                matchingViewResolver.resolveOne(order.getId())
        );
    }

    @Override
    public OrderResponse cancelOrder(
            Long customerId,
            Long orderId,
            String reason
    ) {
        validateCustomerId(customerId);
        validateOrderId(orderId);

        Order order = cancellationService.cancelOwnedOrder(
                customerId,
                orderId,
                reason
        );

        return orderMapper.toResponse(
                order,
                matchingViewResolver.resolveOne(order.getId())
        );
    }

    @Override
    public OrderOutcomeVerificationResponse confirmDeliveryReceived(
            Long customerId,
            Long orderId
    ) {
        validateCustomerId(customerId);
        validateOrderId(orderId);

        return outcomeVerificationService.confirmDeliveryByOwner(
                customerId,
                orderId
        );
    }

    @Override
    public OrderOutcomeVerificationResponse confirmReturnReceived(
            Long customerId,
            Long orderId
    ) {
        validateCustomerId(customerId);
        validateOrderId(orderId);

        return outcomeVerificationService.confirmReturnByOwner(
                customerId,
                orderId
        );
    }

    private void validateCustomerId(Long customerId) {
        if (customerId == null || customerId <= 0) {
            throw new IllegalArgumentException(
                    "Customer ID must be greater than zero"
            );
        }
    }

    private void validateOrderId(Long orderId) {
        if (orderId == null || orderId <= 0) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }

    private void validateGoodsCollectionAmount(
            CreateCustomerOrderRequest request
    ) {
        if (request == null
                || request.goodsCollectionAmount() == null
                || request.goodsCollectionAmount() < 0
                || request.goodsCollectionAmount()
                > BaseConstant.ORDER_MAX_GOODS_COLLECTION_AMOUNT_VND) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    ErrorCode.ORDER_GOODS_COLLECTION_AMOUNT_OUT_OF_RANGE,
                    0,
                    BaseConstant.ORDER_MAX_GOODS_COLLECTION_AMOUNT_VND
            );
        }
    }

    private void validateShippingFeeSelection(
            CreateCustomerOrderRequest request
    ) {
        if (request == null
                || request.shippingFeePayer() == null
                || request.shippingFeePaymentMethod() == null) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }

        if (request.shippingFeePaymentMethod()
                == ShippingFeePaymentMethod.ONLINE
                && request.shippingFeePayer()
                != ShippingFeePayer.SENDER) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    ErrorCode.ORDER_SHIPPING_FEE_PAYMENT_SELECTION_INVALID
            );
        }
    }

}
