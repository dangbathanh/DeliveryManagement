package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.internal.model.DeliveryOfferDecisionResult;
import com.project.delivery.assignment.internal.repository.DeliveryOfferRepository;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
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

        Long orderId = findOrderId(shipperId, offerId);

        DeliveryOfferDecisionResult result =
                transactionalService.accept(offerId, orderId, shipperId);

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

        Long orderId = findOrderId(shipperId, offerId);

        DeliveryOfferDecisionResult result =
                transactionalService.reject(offerId, orderId, shipperId);

        if (result.type()
                != DeliveryOfferDecisionResult.ResultType.REJECTED) {
            throw new IllegalStateException(
                    "Unexpected Offer reject result"
            );
        }
    }

    private Long findOrderId(
            Long shipperId,
            Long offerId
    ) {
        return offerRepository
                .findOrderIdByIdAndShipperId(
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