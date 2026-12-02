package com.foodrescue.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Drives requests and pickups through the real API (owner: Member 3). */
public final class DistributionFixtures {

    private DistributionFixtures() { }

    public static long requestFood(MockMvc mvc, ObjectMapper mapper, String recipientToken, long donationId, String qty) throws Exception {
        String body = mvc.perform(post("/api/donations/" + donationId + "/requests").header("Authorization", "Bearer " + recipientToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":" + qty + "}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(body).at("/data/id").asLong();
    }

    public static void accept(MockMvc mvc, String donorToken, long requestId) throws Exception {
        mvc.perform(patch("/api/requests/" + requestId + "/accept").header("Authorization", "Bearer " + donorToken))
                .andExpect(status().isOk());
    }

    /** Id of the OPEN pickup task created for the request. */
    public static long openPickupFor(MockMvc mvc, ObjectMapper mapper, String volunteerToken, long requestId) throws Exception {
        String body = mvc.perform(get("/api/pickups/open").header("Authorization", "Bearer " + volunteerToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        for (JsonNode p : mapper.readTree(body).get("data")) {
            if (p.get("requestId").asLong() == requestId) return p.get("id").asLong();
        }
        throw new AssertionError("no open pickup for request " + requestId);
    }
}
