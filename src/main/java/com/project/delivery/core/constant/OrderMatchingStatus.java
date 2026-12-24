package com.project.delivery.core.constant;

public enum OrderMatchingStatus {
    OFFERING,
    ASSIGNED,
    EXHAUSTED,
    CANCELLED;

    public boolean canTransitionTo(OrderMatchingStatus next) {
        return switch (this) {
            case OFFERING -> next == ASSIGNED || next == EXHAUSTED || next == CANCELLED;
            case EXHAUSTED -> next == OFFERING || next == ASSIGNED || next == CANCELLED;
            case ASSIGNED -> next == OFFERING || next == ASSIGNED;
            case CANCELLED -> false;
        };
    }

    public OrderMatchingStatus transitionTo(OrderMatchingStatus next) {
        if (!canTransitionTo(next)) {
            throw new IllegalStateException("Matching cannot move from " + this + " to " + next);
        }

        return next;
    }
}
