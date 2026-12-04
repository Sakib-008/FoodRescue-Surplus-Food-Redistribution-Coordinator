package com.foodrescue.pickup.controller;

import com.foodrescue.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static com.foodrescue.support.DistributionFixtures.accept;
import static com.foodrescue.support.DistributionFixtures.openPickupFor;
import static com.foodrescue.support.DistributionFixtures.requestFood;
import static com.foodrescue.support.DonationFixtures.createDonation;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Controller tests of volunteer pickups: OPEN -> ASSIGNED -> PICKED_UP -> DELIVERED. */
class PickupControllerIT extends AbstractIntegrationTest {

    @Test
    void twoFinalDeliveriesCompleteTheSameDonationEvenWhenTheyArriveTogether() throws Exception {
        Session donor = register("DONOR");
        Session firstRecipient = register("RECIPIENT");
        Session secondRecipient = register("RECIPIENT");
        Session volunteer = register("VOLUNTEER");
        long donation = createDonation(mvc, mapper, donor.token(), "10");
        long firstRequest = requestFood(mvc, mapper, firstRecipient.token(), donation, "4");
        long secondRequest = requestFood(mvc, mapper, secondRecipient.token(), donation, "6");
        accept(mvc, donor.token(), firstRequest);
        accept(mvc, donor.token(), secondRequest);
        long firstPickup = collect(volunteer, firstRequest);
        long secondPickup = collect(volunteer, secondRequest);

        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> deliverAfter(start, volunteer, firstPickup));
            var second = executor.submit(() -> deliverAfter(start, volunteer, secondPickup));
            start.countDown();
            assertEquals(200, first.get(15, TimeUnit.SECONDS));
            assertEquals(200, second.get(15, TimeUnit.SECONDS));
        }

        mvc.perform(auth(get("/api/donations/" + donation), donor.token()))
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));
        for (long request : new long[]{firstRequest, secondRequest}) {
            mvc.perform(auth(get("/api/requests/" + request), donor.token()))
                    .andExpect(jsonPath("$.data.status").value("COMPLETED"));
        }
    }

    @Test
    void cancellationAndCollectionCannotBothSucceedForTheSameFood() throws Exception {
        Session donor = register("DONOR");
        Session recipient = register("RECIPIENT");
        Session volunteer = register("VOLUNTEER");
        long donation = createDonation(mvc, mapper, donor.token(), "10");
        long request = requestFood(mvc, mapper, recipient.token(), donation, "4");
        accept(mvc, donor.token(), request);
        long pickup = openPickupFor(mvc, mapper, volunteer.token(), request);
        mvc.perform(auth(patch("/api/pickups/" + pickup + "/accept"), volunteer.token()))
                .andExpect(status().isOk());

        CountDownLatch start = new CountDownLatch(1);
        int cancelled;
        int collected;
        try (var executor = Executors.newFixedThreadPool(2)) {
            var cancel = executor.submit(() -> {
                start.await();
                return mvc.perform(auth(patch("/api/requests/" + request + "/cancel"), recipient.token()))
                        .andReturn().getResponse().getStatus();
            });
            var collect = executor.submit(() -> {
                start.await();
                return mvc.perform(auth(patch("/api/pickups/" + pickup + "/picked-up"), volunteer.token()))
                        .andReturn().getResponse().getStatus();
            });
            start.countDown();
            cancelled = cancel.get(15, TimeUnit.SECONDS);
            collected = collect.get(15, TimeUnit.SECONDS);
        }
        assertTrue(cancelled == 200 && collected == 409 || cancelled == 409 && collected == 200);
        mvc.perform(auth(get("/api/donations/" + donation), donor.token()))
                .andExpect(jsonPath("$.data.quantityAvailable").value(cancelled == 200 ? 10 : 6));
        assertEquals(cancelled == 200 ? "CANCELLED" : "PICKED_UP", jdbc.queryForObject(
                "select status from pickup_tasks where id = ?", String.class, pickup));
    }

    private long collect(Session volunteer, long request) throws Exception {
        long pickup = openPickupFor(mvc, mapper, volunteer.token(), request);
        mvc.perform(auth(patch("/api/pickups/" + pickup + "/accept"), volunteer.token())).andExpect(status().isOk());
        mvc.perform(auth(patch("/api/pickups/" + pickup + "/picked-up"), volunteer.token())).andExpect(status().isOk());
        return pickup;
    }

    private int deliverAfter(CountDownLatch start, Session volunteer, long pickup) throws Exception {
        start.await();
        return mvc.perform(auth(patch("/api/pickups/" + pickup + "/delivered"), volunteer.token()))
                .andReturn().getResponse().getStatus();
    }

    @Test
    void volunteerDeliversStepByStepAndTheRequestCompletes() throws Exception {
        Session donor = register("DONOR");
        Session recipient = register("RECIPIENT");
        Session volunteer = register("VOLUNTEER");
        long donation = createDonation(mvc, mapper, donor.token(), "4");
        long request = requestFood(mvc, mapper, recipient.token(), donation, "4");
        accept(mvc, donor.token(), request);
        long pickup = openPickupFor(mvc, mapper, volunteer.token(), request);

        mvc.perform(auth(patch("/api/pickups/" + pickup + "/accept"), volunteer.token())).andExpect(status().isOk());
        mvc.perform(auth(patch("/api/pickups/" + pickup + "/delivered"), volunteer.token()))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.error.code").value("INVALID_STATUS_TRANSITION"));
        mvc.perform(auth(patch("/api/pickups/" + pickup + "/picked-up"), volunteer.token())).andExpect(status().isOk());
        mvc.perform(auth(patch("/api/pickups/" + pickup + "/delivered"), volunteer.token())).andExpect(status().isOk());

        mvc.perform(auth(get("/api/requests/" + request), recipient.token())).andExpect(jsonPath("$.data.status").value("COMPLETED"));
        mvc.perform(auth(get("/api/donations/" + donation), donor.token())).andExpect(jsonPath("$.data.status").value("COMPLETED"));
    }

    @Test
    void recipientCannotCancelOnceTheFoodWasCollectedAndOthersCannotUsePickups() throws Exception {
        Session donor = register("DONOR");
        Session recipient = register("RECIPIENT");
        Session volunteer = register("VOLUNTEER");
        long donation = createDonation(mvc, mapper, donor.token(), "10");
        long request = requestFood(mvc, mapper, recipient.token(), donation, "4");
        accept(mvc, donor.token(), request);
        long pickup = openPickupFor(mvc, mapper, volunteer.token(), request);
        mvc.perform(auth(patch("/api/pickups/" + pickup + "/accept"), volunteer.token())).andExpect(status().isOk());
        mvc.perform(auth(patch("/api/pickups/" + pickup + "/picked-up"), volunteer.token())).andExpect(status().isOk());

        mvc.perform(auth(patch("/api/requests/" + request + "/cancel"), recipient.token()))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.error.code").value("PICKUP_IN_PROGRESS"));
        mvc.perform(auth(get("/api/pickups/open"), recipient.token())).andExpect(status().isForbidden());
    }
}
