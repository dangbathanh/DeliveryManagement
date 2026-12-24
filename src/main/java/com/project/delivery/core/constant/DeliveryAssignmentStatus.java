package com.project.delivery.core.constant;

public enum DeliveryAssignmentStatus {
    ACTIVE,
    COMPLETED,
    CANCELLED;

    public boolean canTransitionTo(DeliveryAssignmentStatus next) {
        return this == ACTIVE && next != ACTIVE;
    }

    public DeliveryAssignmentStatus transitionTo(DeliveryAssignmentStatus next) {
        if (!canTransitionTo(next)) {
            throw new IllegalStateException("Assignment cannot move from " + this + " to " + next);
        }

        return next;
    }
}
