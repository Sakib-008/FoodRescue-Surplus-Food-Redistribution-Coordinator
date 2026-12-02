package com.foodrescue.pickup.entity;

import com.foodrescue.common.exception.ApiException;
import java.util.EnumSet;
import java.util.Set;

public enum PickupStatus {
    OPEN, ASSIGNED, PICKED_UP, DELIVERED, CANCELLED;

    public Set<PickupStatus> allowedNext() {
        return switch (this) {
            case OPEN -> EnumSet.of(ASSIGNED, CANCELLED);
            case ASSIGNED -> EnumSet.of(OPEN, PICKED_UP, CANCELLED);   // ASSIGNED -> OPEN = volunteer declines
            case PICKED_UP -> EnumSet.of(DELIVERED);
            case DELIVERED, CANCELLED -> EnumSet.noneOf(PickupStatus.class);
        };
    }

    public boolean canTransitionTo(PickupStatus next) {
        return allowedNext().contains(next);
    }

    public PickupStatus requireTransitionTo(PickupStatus next) {
        if (!canTransitionTo(next)) {
            throw ApiException.conflict("INVALID_STATUS_TRANSITION",
                    "Pickup cannot move from " + this + " to " + next);
        }
        return next;
    }
}
