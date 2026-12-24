package com.project.delivery.assignment.internal.service.impl;

import com.project.delivery.assignment.api.dto.response.ShipperAssignmentResponse;
import com.project.delivery.assignment.api.dto.response.ShipperOfferResponse;
import com.project.delivery.assignment.api.service.ShipperAssignmentService;
import com.project.delivery.assignment.api.service.ShipperOfferService;
import com.project.delivery.assignment.internal.entity.DeliveryOffer;
import com.project.delivery.assignment.internal.mapper.DeliveryOfferMapper;
import com.project.delivery.assignment.internal.repository.DeliveryOfferRepository;
import com.project.delivery.assignment.internal.service.DeliveryOfferDecisionTransactionalService;
import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.DeliveryOfferStatus;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.order.api.dto.response.OfferOrderPreview;
import com.project.delivery.order.api.service.OrderAssignmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ShipperOfferServiceImpl
        implements ShipperOfferService {

    private final DeliveryOfferRepository offerRepository;
    private final OrderAssignmentService orderService;
    private final DeliveryOfferDecisionTransactionalService decisionService;
    private final ShipperAssignmentService assignmentService;
    private final DeliveryOfferMapper offerMapper;


    @Override
    @Transactional(readOnly = true)
    public PagedData<ShipperOfferResponse> getOffers(
            Long shipperId,
            int page,
            int size
    ) {
        validateShipperId(shipperId);
        validatePageRequest(page, size);

        PageRequest pageRequest = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.asc("expiresAt"),
                        Sort.Order.asc("id")
                )
        );

        Page<DeliveryOffer> offers =
                offerRepository
                        .findByShipperIdAndStatusAndExpiresAtAfter(
                                shipperId,
                                DeliveryOfferStatus.PENDING,
                                Instant.now().plus(
                                        BaseConstant.DELIVERY_OFFER_GRACE_PERIOD
                                ),
                                pageRequest
                        );

        Map<Long, OfferOrderPreview> previews =
                getOrderPreviews(offers.getContent());

        List<ShipperOfferResponse> content =
                offers.getContent().stream()
                        .map(offer -> offerMapper.toResponse(
                                offer,
                                requireOrderPreview(
                                        offer,
                                        previews
                                )
                        ))
                        .toList();

        return PagedData.<ShipperOfferResponse>builder()
                .page(offers.getNumber())
                .size(offers.getSize())
                .totalElements(offers.getTotalElements())
                .totalPages(offers.getTotalPages())
                .content(content)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ShipperOfferResponse getOffer(
            Long shipperId,
            Long offerId
    ) {
        validateShipperId(shipperId);
        validateOfferId(offerId);

        DeliveryOffer offer = offerRepository
                .findByIdAndShipperId(
                        offerId,
                        shipperId
                )
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.DELIVERY_OFFER_NOT_FOUND
                ));

        Map<Long, OfferOrderPreview> previews =
                orderService.getOfferPreviews(
                        Set.of(offer.getOrderId())
                );

        return offerMapper.toResponse(
                offer,
                requireOrderPreview(
                        offer,
                        previews
                )
        );
    }

    @Override
    public ShipperAssignmentResponse acceptOffer(
            Long shipperId,
            Long offerId
    ) {
        validateShipperId(shipperId);
        validateOfferId(offerId);

        /*
         * decisionService không mở outer transaction.
         * Transaction accept đã commit trước khi query Assignment.
         */
        Long assignmentId = decisionService
                .accept(offerId, findOrderId(shipperId, offerId), shipperId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.CONFLICT,
                        ErrorCode.DELIVERY_OFFER_EXPIRED
                ));

        ShipperAssignmentResponse response =
                assignmentService.getCurrentAssignment(
                        shipperId
                );

        if (!Objects.equals(
                response.assignmentId(),
                assignmentId
        )) {
            throw new IllegalStateException(
                    "Accepted Assignment is not Shipper current Assignment"
            );
        }

        return response;
    }

    @Override
    public void rejectOffer(
            Long shipperId,
            Long offerId
    ) {
        validateShipperId(shipperId);
        validateOfferId(offerId);

        decisionService.reject(offerId, findOrderId(shipperId, offerId), shipperId);
    }

    private Long findOrderId(
            Long shipperId,
            Long offerId
    ) {
        return offerRepository.findOrderIdByIdAndShipperId(offerId, shipperId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.DELIVERY_OFFER_NOT_FOUND
                ));
    }

    private Map<Long, OfferOrderPreview> getOrderPreviews(
            List<DeliveryOffer> offers
    ) {
        if (offers.isEmpty()) {
            return Map.of();
        }

        Set<Long> orderIds = offers.stream()
                .map(DeliveryOffer::getOrderId)
                .collect(Collectors.toUnmodifiableSet());

        return orderService.getOfferPreviews(orderIds);
    }

    private OfferOrderPreview requireOrderPreview(
            DeliveryOffer offer,
            Map<Long, OfferOrderPreview> previews
    ) {
        OfferOrderPreview preview =
                previews.get(offer.getOrderId());

        if (preview == null) {
            throw new IllegalStateException(
                    "Offer Order preview is missing"
            );
        }

        return preview;
    }

    private void validateShipperId(Long shipperId) {
        if (shipperId == null || shipperId <= 0) {
            throw new IllegalArgumentException(
                    "Shipper ID must be greater than zero"
            );
        }
    }

    private void validateOfferId(Long offerId) {
        if (offerId == null || offerId <= 0) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }

    private void validatePageRequest(
            int page,
            int size
    ) {
        if (page < 0
                || size <= 0
                || size > BaseConstant.ASSIGNMENT_MAX_PAGE_SIZE) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }
}