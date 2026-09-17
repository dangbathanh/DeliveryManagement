package com.project.order_and_delivery_management.assignment.internal.service;

import com.project.order_and_delivery_management.assignment.internal.model.DeliveryOfferDecisionResult;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryOfferRepository;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryOfferRoutingProjection;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DeliveryOfferDecisionService {

    private final DeliveryOfferRepository offerRepository;
    private final DeliveryOfferDecisionTransactionalService
            transactionalService;

    /*
     * Không thêm @Transactional vào wrapper này.
     */
    public Long accept(
            Long shipperId,
            Long offerId
    ) {
        validateInput(shipperId, offerId);

        DeliveryOfferRoutingProjection routing =
                findOwnedRouting(shipperId, offerId);

        DeliveryOfferDecisionResult result =
                transactionalService.accept(
                        routing.getOfferId(),
                        routing.getOrderId(),
                        routing.getMatchingId(),
                        routing.getShipperId()
                );

        if (result.type()
                == DeliveryOfferDecisionResult.ResultType.EXPIRED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.DELIVERY_OFFER_EXPIRED
            );
        }

        if (result.type()
                != DeliveryOfferDecisionResult.ResultType.ACCEPTED
                && result.type()
                != DeliveryOfferDecisionResult
                .ResultType.ALREADY_ACCEPTED) {
            throw new IllegalStateException(
                    "Unexpected Offer accept result"
            );
        }

        return result.assignmentId();
    }

    /*
     * Không thêm @Transactional vào wrapper này.
     */
    public void reject(
            Long shipperId,
            Long offerId
    ) {
        validateInput(shipperId, offerId);

        DeliveryOfferRoutingProjection routing =
                findOwnedRouting(shipperId, offerId);

        DeliveryOfferDecisionResult result =
                transactionalService.reject(
                        routing.getOfferId(),
                        routing.getOrderId(),
                        routing.getMatchingId(),
                        routing.getShipperId()
                );

        if (result.type()
                != DeliveryOfferDecisionResult.ResultType.REJECTED) {
            throw new IllegalStateException(
                    "Unexpected Offer reject result"
            );
        }
    }

    private DeliveryOfferRoutingProjection findOwnedRouting(
            Long shipperId,
            Long offerId
    ) {
        return offerRepository
                .findRoutingByIdAndShipperId(
                        offerId,
                        shipperId
                )
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.DELIVERY_OFFER_NOT_FOUND
                ));
    }

    private void validateInput(
            Long shipperId,
            Long offerId
    ) {
        if (shipperId == null || shipperId <= 0
                || offerId == null || offerId <= 0) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }
}