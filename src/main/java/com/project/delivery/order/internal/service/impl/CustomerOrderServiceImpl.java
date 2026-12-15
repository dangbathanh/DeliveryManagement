package com.project.delivery.order.internal.service.impl;

import com.project.delivery.assignment.api.dto.response.OrderMatchingView;
import com.project.delivery.core.constant.*;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.core.util.ConstraintViolationUtils;
import com.project.delivery.core.util.TextNormalizer;
import com.project.delivery.order.api.dto.request.CreateCustomerOrderRequest;
import com.project.delivery.order.api.dto.request.EstimateCustomerOrderRequest;
import com.project.delivery.order.api.dto.request.OrderAddressRequest;
import com.project.delivery.order.api.dto.request.OrderLocationRequest;
import com.project.delivery.order.api.dto.response.CustomerOrderEstimateResponse;
import com.project.delivery.order.api.dto.response.CustomerOrderSummaryResponse;
import com.project.delivery.order.api.dto.response.OrderOutcomeVerificationResponse;
import com.project.delivery.order.api.dto.response.OrderResponse;
import com.project.delivery.order.api.service.CustomerOrderService;
import com.project.delivery.order.internal.entity.Order;
import com.project.delivery.order.internal.mapper.OrderMapper;
import com.project.delivery.order.internal.model.OrderQueryCriteria;
import com.project.delivery.order.internal.repository.OrderRepository;
import com.project.delivery.order.internal.repository.OrderSpecifications;
import com.project.delivery.order.internal.service.OrderCancellationTransactionalService;
import com.project.delivery.order.internal.service.OrderCodeGenerator;
import com.project.delivery.order.internal.service.OrderRequestFingerprint;
import com.project.delivery.order.internal.service.OrderCreationTransactionalService;
import com.project.delivery.order.internal.service.OrderMatchingViewResolver;
import com.project.delivery.order.internal.service.OrderOutcomeVerificationTransactionalService;
import com.project.delivery.pricing.api.dto.request.ShippingPricingRequest;
import com.project.delivery.pricing.api.dto.response.ShippingQuote;
import com.project.delivery.pricing.api.service.ShippingPricingService;
import com.project.delivery.routing.api.dto.RouteCalculationResult;
import com.project.delivery.routing.api.dto.request.RouteCalculationRequest;
import com.project.delivery.routing.api.model.RoutePoint;
import com.project.delivery.routing.api.service.RouteCalculationService;
import com.project.delivery.customer.api.service.CustomerAccountLookupService;
import com.project.delivery.voucher.api.dto.response.VoucherDiscountEstimate;
import com.project.delivery.voucher.api.service.VoucherRedemptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerOrderServiceImpl implements CustomerOrderService {

    private final RouteCalculationService routeCalculationService;
    private final OrderCreationTransactionalService transactionalService;
    private final ShippingPricingService shippingPricingService;
    private final OrderRepository orderRepository;
    private final OrderMatchingViewResolver matchingViewResolver;
    private final OrderMapper orderMapper;
    private final CustomerAccountLookupService customerAccountLookupService;
    private final OrderCancellationTransactionalService cancellationService;
    private final OrderOutcomeVerificationTransactionalService outcomeVerificationService;
    private final VoucherRedemptionService voucherRedemptionService;
    private final OrderCodeGenerator orderCodeGenerator;
    private final OrderRequestFingerprint requestFingerprint;

    @Override
    @Transactional(propagation = Propagation.NEVER)
    public OrderResponse createOrder(
            Long customerId,
            String idempotencyKey,
            CreateCustomerOrderRequest request
    ) {
        String normalizedKey = normalizeIdempotencyKey(idempotencyKey);
        String requestHash = requestFingerprint.hash(request);

        Optional<OrderResponse> replay = findReplay(
                customerId,
                normalizedKey,
                requestHash
        );

        if (replay.isPresent()) {
            return replay.get();
        }

        validateShippingFeeSelection(request);

        PreparedPricing pricing = preparePricing(
                toLocation(request.from()),
                toLocation(request.to()),
                request.goodsType(),
                request.goodsWeightTier()
        );

        Long receiverCustomerId = customerAccountLookupService
                .findCustomerIdByPhoneNumber(request.to().phone())
                .orElse(null);

        try {
            return createWithUniqueOrderCode(
                    customerId,
                    normalizedKey,
                    requestHash,
                    request,
                    pricing,
                    receiverCustomerId
            );
        } catch (DataIntegrityViolationException exception) {
            if (!ConstraintViolationUtils.isViolationOf(
                    exception,
                    BaseConstant.ORDER_IDEMPOTENCY_UNIQUE_CONSTRAINT
            )) {
                throw exception;
            }

            return findReplay(customerId, normalizedKey, requestHash)
                    .orElseThrow(() -> exception);
        }
    }

    private Optional<OrderResponse> findReplay(
            Long customerId,
            String idempotencyKey,
            String requestHash
    ) {
        return orderRepository
                .findByCustomerIdAndIdempotencyKey(customerId, idempotencyKey)
                .map(order -> {
                    if (!requestHash.equals(order.getRequestHash())) {
                        throw new BusinessException(
                                HttpStatus.UNPROCESSABLE_CONTENT,
                                ErrorCode.ORDER_IDEMPOTENCY_KEY_REUSED
                        );
                    }

                    return orderMapper.toResponse(
                            order,
                            matchingViewResolver.resolveOne(order.getId())
                    );
                });
    }

    private String normalizeIdempotencyKey(String idempotencyKey) {
        String normalized = TextNormalizer.trimToNull(idempotencyKey);

        if (normalized == null
                || normalized.length()
                > BaseConstant.ORDER_IDEMPOTENCY_KEY_MAX_LENGTH) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.ORDER_IDEMPOTENCY_KEY_INVALID
            );
        }

        return normalized;
    }

    private OrderResponse createWithUniqueOrderCode(
            Long customerId,
            String idempotencyKey,
            String requestHash,
            CreateCustomerOrderRequest request,
            PreparedPricing pricing,
            Long receiverCustomerId
    ) {
        for (int attempt = 1; ; attempt++) {
            String orderCode = orderCodeGenerator.generate();

            try {
                return transactionalService.create(
                        orderCode,
                        customerId,
                        idempotencyKey,
                        requestHash,
                        request,
                        pricing.route(),
                        pricing.quote(),
                        receiverCustomerId
                );
            } catch (DataIntegrityViolationException exception) {
                if (attempt >= BaseConstant.ORDER_CODE_MAX_ATTEMPTS
                        || !ConstraintViolationUtils.isViolationOf(
                        exception,
                        BaseConstant.ORDER_CODE_UNIQUE_CONSTRAINT
                )) {
                    throw exception;
                }

                log.warn(
                        "Order code collision orderCode={} attempt={}",
                        orderCode,
                        attempt
                );
            }
        }
    }

    private OrderLocationRequest toLocation(OrderAddressRequest address) {
        return new OrderLocationRequest(
                address.latitude(),
                address.longitude()
        );
    }

    @Override
    @Transactional(propagation = Propagation.NEVER)
    public CustomerOrderEstimateResponse estimateOrder(
            Long customerId,
            EstimateCustomerOrderRequest request
    ) {

        PreparedPricing pricing = preparePricing(
                request.from(),
                request.to(),
                request.goodsType(),
                request.goodsWeightTier()
        );

        ShippingQuote quote = pricing.quote();

        VoucherDiscountEstimate voucher = estimateVoucherIfRequested(
                customerId,
                request.voucherCode(),
                quote.grossShippingFee()
        );

        return orderMapper.toEstimateResponse(
                pricing.route(),
                quote,
                voucher
        );
    }

    private VoucherDiscountEstimate estimateVoucherIfRequested(
            Long customerId,
            String voucherCode,
            long grossShippingFee
    ) {
        if (voucherCode == null || voucherCode.isBlank()) {
            return new VoucherDiscountEstimate(
                    null,
                    0L,
                    grossShippingFee
            );
        }

        return voucherRedemptionService.estimateDiscount(
                customerId,
                voucherCode,
                grossShippingFee
        );
    }

    private PreparedPricing preparePricing(
            OrderLocationRequest from,
            OrderLocationRequest to,
            GoodsType goodsType,
            GoodsWeightTier goodsWeightTier
    ) {
        RouteCalculationResult route = routeCalculationService.calculate(
                new RouteCalculationRequest(
                        new RoutePoint(
                                from.latitude(),
                                from.longitude()
                        ),
                        new RoutePoint(
                                to.latitude(),
                                to.longitude()
                        ),
                        RoutingTravelMode.TWO_WHEELER
                )
        );

        ShippingQuote quote = shippingPricingService.calculate(
                new ShippingPricingRequest(
                        route.distanceMeters(),
                        goodsType,
                        goodsWeightTier
                )
        );

        return new PreparedPricing(route, quote);
    }

    private record PreparedPricing(
            RouteCalculationResult route,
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
        validateOrderId(orderId);

        return outcomeVerificationService.confirmReturnByOwner(
                customerId,
                orderId
        );
    }

    private void validateOrderId(Long orderId) {
        if (orderId == null || orderId <= 0) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }

    private void validateShippingFeeSelection(
            CreateCustomerOrderRequest request
    ) {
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
