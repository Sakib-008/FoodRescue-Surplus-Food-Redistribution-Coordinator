package com.foodrescue.request.controller;

import com.foodrescue.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;

import static com.foodrescue.support.DistributionFixtures.accept;
import static com.foodrescue.support.DistributionFixtures.requestFood;
import static com.foodrescue.support.DonationFixtures.createDonation;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Controller tests of the request workflow. */
class RequestControllerIT extends AbstractIntegrationTest {

    @Test
    void cancelledAcceptedRequestCanBeRemovedWithoutLeavingAPickup() throws Exception {
        Session donor = register("DONOR");
        Session recipient = register("RECIPIENT");
        long donation = createDonation(mvc, mapper, donor.token(), "10");
        long request = requestFood(mvc, mapper, recipient.token(), donation, "4");
        accept(mvc, donor.token(), request);

        mvc.perform(auth(patch("/api/requests/" + request + "/cancel"), recipient.token()))
                .andExpect(status().isOk());
        mvc.perform(auth(delete("/api/requests/" + request), recipient.token()))
                .andExpect(status().isNoContent());

        org.junit.jupiter.api.Assertions.assertEquals(0, jdbc.queryForObject(
                "select count(*) from pickup_tasks where request_id = ?", Integer.class, request));
        mvc.perform(auth(get("/api/donations/" + donation), donor.token()))
                .andExpect(jsonPath("$.data.quantityAvailable").value(10));
    }

    @Test
    void acceptingReservesStockAndNotifiesTheRecipient() throws Exception {
        Session donor = register("DONOR");
        Session recipient = register("RECIPIENT");
        long donation = createDonation(mvc, mapper, donor.token(), "10");
        long request = requestFood(mvc, mapper, recipient.token(), donation, "4");

        accept(mvc, donor.token(), request);

        mvc.perform(auth(get("/api/donations/" + donation), donor.token())).andExpect(jsonPath("$.data.quantityAvailable").value(6));
        mvc.perform(auth(get("/api/notifications/unread-count"), recipient.token())).andExpect(jsonPath("$.data.count").value(1));
    }

    @Test
    void acceptedQuantitiesCanNeverExceedTheStock() throws Exception {
        Session donor = register("DONOR");
        Session a = register("RECIPIENT");
        Session b = register("RECIPIENT");
        long donation = createDonation(mvc, mapper, donor.token(), "10");
        long first = requestFood(mvc, mapper, a.token(), donation, "7");
        long second = requestFood(mvc, mapper, b.token(), donation, "6");

        accept(mvc, donor.token(), first);
        mvc.perform(auth(patch("/api/requests/" + second + "/accept"), donor.token()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("INSUFFICIENT_QUANTITY"));
        mvc.perform(auth(get("/api/donations/" + donation), donor.token())).andExpect(jsonPath("$.data.quantityAvailable").value(3));
    }

    @Test
    void pendingRequestCanBeEditedAndDeletedButAnAcceptedOneCannot() throws Exception {
        Session donor = register("DONOR");
        Session recipient = register("RECIPIENT");
        long donation = createDonation(mvc, mapper, donor.token(), "10");
        long pending = requestFood(mvc, mapper, recipient.token(), donation, "2");

        mvc.perform(jsonBody(auth(put("/api/requests/" + pending), recipient.token()), "{\"quantity\":3}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.quantityRequested").value(3));
        mvc.perform(auth(delete("/api/requests/" + pending), recipient.token())).andExpect(status().isNoContent());

        long accepted = requestFood(mvc, mapper, recipient.token(), donation, "2");
        accept(mvc, donor.token(), accepted);
        mvc.perform(auth(delete("/api/requests/" + accepted), recipient.token()))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.error.code").value("REQUEST_NOT_REMOVABLE"));
    }
}
