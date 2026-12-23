package com.project.delivery.core.constant;

public enum DeliveryOfferStatus {
    PENDING,
    ACCEPTED,
    REJECTED,
    CANCELLED;

    public boolean canTransitionTo(DeliveryOfferStatus next) {
        return this == PENDING && next != PENDING;
    }

    public DeliveryOfferStatus transitionTo(DeliveryOfferStatus next) {
        if (!canTransitionTo(next)) {
            throw new IllegalStateException("Offer cannot move from " + this + " to " + next);
        }

        return next;
    }
}
