package com.foodrescue.pickup.dto;

import com.foodrescue.pickup.entity.PickupStatus;
import java.math.BigDecimal;
import java.time.Instant;

public final class PickupDtos {
    private PickupDtos() { }

    public record PickupResponse(Long id, Long requestId, Long donationId, String foodName, String unit,
                                 BigDecimal quantity, String pickupAddress, Instant pickupFrom, Instant pickupTo,
                                 PickupStatus status, Long volunteerId, Instant collectedAt, Instant deliveredAt) { }
}
