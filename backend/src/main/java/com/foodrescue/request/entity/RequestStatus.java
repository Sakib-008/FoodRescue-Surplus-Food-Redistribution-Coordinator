package com.foodrescue.request.entity;

import com.foodrescue.common.exception.ApiException;
import java.util.EnumSet;
import java.util.Set;

public enum RequestStatus {
    PENDING, ACCEPTED, REJECTED, CANCELLED, COMPLETED;

    public Set<RequestStatus> allowedNext() {
        return switch (this) {
            case PENDING -> EnumSet.of(ACCEPTED, REJECTED, CANCELLED);
            case ACCEPTED -> EnumSet.of(COMPLETED, CANCELLED);
            case REJECTED, CANCELLED, COMPLETED -> EnumSet.noneOf(RequestStatus.class);
        };
    }

    public boolean canTransitionTo(RequestStatus next) {
        return allowedNext().contains(next);
    }

    public RequestStatus requireTransitionTo(RequestStatus next) {
        if (!canTransitionTo(next)) {
            throw ApiException.conflict("INVALID_STATUS_TRANSITION",
                    "Request cannot move from " + this + " to " + next);
        }
        return next;
    }
}
