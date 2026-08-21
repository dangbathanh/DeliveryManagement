package com.project.order_and_delivery_management.order.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.*;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.order.api.dto.request.CreateCustomerOrderRequest;
import com.project.order_and_delivery_management.order.api.dto.response.CustomerOrderSummaryResponse;
import com.project.order_and_delivery_management.order.api.dto.response.OrderResponse;
import com.project.order_and_delivery_management.order.api.service.CustomerOrderService;
import com.project.order_and_delivery_management.order.internal.entity.Order;
import com.project.order_and_delivery_management.order.internal.mapper.OrderMapper;
import com.project.order_and_delivery_management.order.internal.model.OrderQueryCriteria;
import com.project.order_and_delivery_management.order.internal.repository.OrderRepository;
import com.project.order_and_delivery_management.order.internal.repository.OrderSpecifications;
import com.project.order_and_delivery_management.order.internal.service.OrderCancellationTransactionalService;
import com.project.order_and_delivery_management.order.internal.service.OrderCreationTransactionalService;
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

@Service
@RequiredArgsConstructor
public class CustomerOrderServiceImpl implements CustomerOrderService {

    private final CustomerOrderCreationContextService creationContextService;
    private final RouteCalculationService routeCalculationService;
    private final OrderCreationTransactionalService transactionalService;
    private final ShippingPricingService shippingPricingService;
    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final CustomerAccountLookupService customerAccountLookupService;
    private final OrderCancellationTransactionalService cancellationService;

    @Override
    @Transactional(propagation = Propagation.NEVER)
    public OrderResponse createOrder(
            Long customerId,
            CreateCustomerOrderRequest request
    ) {
        CustomerOrderCreationContext context =
                creationContextService.getCreationContext(
                        customerId,
                        request.pickupAddressId()
                );

        Long receiverCustomerId = customerAccountLookupService
                .findCustomerIdByPhoneNumber(
                        request.receiverPhone()
                )
                .orElse(null);

        if (request.paymentMethod() == OrderPaymentMethod.ONLINE
                && receiverCustomerId == null) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    ErrorCode.RECEIVER_ACCOUNT_REQUIRED_FOR_ONLINE_PAYMENT
            );
        }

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
                request.deliveryProvinceCode().trim()
        );

        ShippingQuote quote = shippingPricingService.calculate(
                new ShippingPricingRequest(
                        route.distanceMeters(),
                        routeScope,
                        request.goodsType(),
                        request.goodsWeightTier()
                )
        );

        return transactionalService.create(
                request,
                context,
                route,
                quote,
                receiverCustomerId
        );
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

        return PagedData.<CustomerOrderSummaryResponse>builder()
                .page(orders.getNumber())
                .size(orders.getSize())
                .totalElements(orders.getTotalElements())
                .totalPages(orders.getTotalPages())
                .content(
                        orderMapper.toSummaryResponses(
                                orders.getContent()
                        )
                )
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

        return orderMapper.toResponse(order);
    }

    @Override
    public OrderResponse cancelOrder(
            Long customerId,
            Long orderId,
            String reason
    ) {
        validateCustomerId(customerId);
        validateOrderId(orderId);

        return orderMapper.toResponse(
                cancellationService.cancelOwnedOrder(
                        customerId,
                        orderId,
                        reason
                )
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

}