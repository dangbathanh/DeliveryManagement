package com.project.delivery.core.constant;

public enum OrderStatus {
    PENDING_PAYMENT,
    CREATED,
    ASSIGNED,
    PICKED_UP,
    IN_DELIVERY,
    DELIVERED,
    RETURNING,
    RETURNED,
    CANCELLED;

    public boolean canTransitionTo(OrderStatus next) {
        return switch (this) {
            case PENDING_PAYMENT -> next == CREATED || next == CANCELLED;
            case CREATED -> next == PENDING_PAYMENT || next == ASSIGNED || next == CANCELLED;
            case ASSIGNED -> next == CREATED || next == PICKED_UP;
            case PICKED_UP -> next == IN_DELIVERY;
            case IN_DELIVERY -> next == DELIVERED || next == RETURNING;
            case RETURNING -> next == RETURNED;
            case DELIVERED, RETURNED, CANCELLED -> false;
        };
    }

    public OrderStatus transitionTo(OrderStatus next) {
        if (!canTransitionTo(next)) {
            throw new IllegalStateException("Order cannot move from " + this + " to " + next);
        }

        return next;
    }
}
