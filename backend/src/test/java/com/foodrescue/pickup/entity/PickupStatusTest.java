package com.foodrescue.pickup.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PickupStatusTest {

    @Test
    void stepsCannotBeSkippedButAVolunteerMayDecline() {
        assertTrue(PickupStatus.OPEN.canTransitionTo(PickupStatus.ASSIGNED));
        assertTrue(PickupStatus.ASSIGNED.canTransitionTo(PickupStatus.PICKED_UP));
        assertTrue(PickupStatus.PICKED_UP.canTransitionTo(PickupStatus.DELIVERED));
        assertTrue(PickupStatus.ASSIGNED.canTransitionTo(PickupStatus.OPEN));
        assertFalse(PickupStatus.OPEN.canTransitionTo(PickupStatus.DELIVERED));
        assertFalse(PickupStatus.PICKED_UP.canTransitionTo(PickupStatus.CANCELLED));
    }
}
