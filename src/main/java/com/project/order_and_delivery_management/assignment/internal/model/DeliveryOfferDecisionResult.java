package com.project.order_and_delivery_management.assignment.internal.model;

public record DeliveryOfferDecisionResult(
        ResultType type,
        Long assignmentId
) {

    public enum ResultType {
        ACCEPTED,
        ALREADY_ACCEPTED,
        REJECTED,
        EXPIRED
    }

    public static DeliveryOfferDecisionResult accepted(
            Long assignmentId
    ) {
        return new DeliveryOfferDecisionResult(
                ResultType.ACCEPTED,
                assignmentId
        );
    }

    public static DeliveryOfferDecisionResult alreadyAccepted(
            Long assignmentId
    ) {
        return new DeliveryOfferDecisionResult(
                ResultType.ALREADY_ACCEPTED,
                assignmentId
        );
    }

    public static DeliveryOfferDecisionResult rejected() {
        return new DeliveryOfferDecisionResult(
                ResultType.REJECTED,
                null
        );
    }

    public static DeliveryOfferDecisionResult expired() {
        return new DeliveryOfferDecisionResult(
                ResultType.EXPIRED,
                null
        );
    }
}