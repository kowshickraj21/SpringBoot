package com.example.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.auction.entity.Auction;
import com.example.auction.repository.AuctionRepository;
import com.example.auction.repository.BidRepository;
import com.example.auction.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class AuctionApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired AuctionRepository auctions;
    @Autowired BidRepository bids;

    @BeforeEach
    void clean() {
        bids.deleteAll();
        auctions.deleteAll();
        users.deleteAll();
    }

    // ---------- helpers ----------

    private String register(String name) throws Exception {
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + name + "\",\"email\":\"" + name
                        + "@example.com\",\"password\":\"password123\"}"))
                .andExpect(status().isCreated());
        String body = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + name + "\",\"password\":\"password123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(body).get("accessToken").asText();
    }

    private ResultActions createAuction(String token, Instant end) throws Exception {
        return mvc.perform(post("/auctions").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Vintage Watch\",\"startingPrice\":100.00,\"minIncrement\":5,"
                        + "\"endTime\":\"" + end + "\"}"));
    }

    private long newAuction(String token) throws Exception {
        String body = createAuction(token, Instant.now().plus(1, ChronoUnit.HOURS))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    private ResultActions bid(String token, long auctionId, String amount) throws Exception {
        return mvc.perform(post("/auctions/" + auctionId + "/bids").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\":" + amount + "}"));
    }

    // ---------- tests ----------

    @Test
    void registerLoginAndMe() throws Exception {
        String token = register("alice");
        mvc.perform(get("/auth/me").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"));
        mvc.perform(get("/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void duplicateRegistrationAndBadLogin() throws Exception {
        register("alice");
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"alice\",\"email\":\"other@example.com\",\"password\":\"password123\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"alice\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createAndSearchAuctions() throws Exception {
        String seller = register("seller");
        createAuction(seller, Instant.now().plus(1, ChronoUnit.HOURS))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currentPrice").value(100.0))
                .andExpect(jsonPath("$.open").value(true));

        createAuction(seller, Instant.now().minus(1, ChronoUnit.HOURS)).andExpect(status().isBadRequest());
        createAuction("Bearer junk", Instant.now().plus(1, ChronoUnit.HOURS)).andExpect(status().isUnauthorized());

        mvc.perform(get("/auctions")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/auctions").param("q", "watch")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/auctions").param("q", "nothing")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void biddingRules() throws Exception {
        String seller = register("seller");
        String bob = register("bob");
        String carol = register("carol");
        long id = newAuction(seller);

        bid(seller, id, "150").andExpect(status().isForbidden());              // seller can't bid
        bid(bob, id, "99").andExpect(status().isUnprocessableEntity());        // below starting price
        bid(bob, id, "100").andExpect(status().isCreated());
        bid(bob, id, "200").andExpect(status().isConflict());                  // already highest
        bid(carol, id, "104").andExpect(status().isUnprocessableEntity());     // below increment
        bid(carol, id, "105").andExpect(status().isCreated());
        bid("Bearer none", id, "300").andExpect(status().isUnauthorized());

        mvc.perform(get("/auctions/" + id))
                .andExpect(jsonPath("$.currentPrice").value(105.0))
                .andExpect(jsonPath("$.bidCount").value(2));
        mvc.perform(get("/auctions/" + id + "/bids"))
                .andExpect(jsonPath("$[0].amount").value(105.0))
                .andExpect(jsonPath("$[1].amount").value(100.0));
    }

    @Test
    void editAndCancel() throws Exception {
        String seller = register("seller");
        String bob = register("bob");
        long id = newAuction(seller);

        mvc.perform(patch("/auctions/" + id).header("Authorization", bob)
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Hacked\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/auctions/" + id).header("Authorization", seller)
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"New title\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("New title"));

        bid(bob, id, "100").andExpect(status().isCreated());
        mvc.perform(delete("/auctions/" + id).header("Authorization", seller)).andExpect(status().isConflict());

        long id2 = newAuction(seller);
        mvc.perform(delete("/auctions/" + id2).header("Authorization", seller)).andExpect(status().isNoContent());
        bid(bob, id2, "100").andExpect(status().isConflict());
    }

    @Test
    void closeAndResult() throws Exception {
        String seller = register("seller");
        String bob = register("bob");
        String carol = register("carol");
        long id = newAuction(seller);
        bid(bob, id, "120").andExpect(status().isCreated());

        mvc.perform(get("/auctions/" + id + "/result")).andExpect(status().isConflict());
        mvc.perform(post("/auctions/" + id + "/close").header("Authorization", seller))
                .andExpect(status().isConflict()); // not ended yet

        // move the end time into the past
        Auction a = auctions.findById(id).orElseThrow();
        a.setEndTime(Instant.now().minus(1, ChronoUnit.MINUTES));
        auctions.save(a);

        bid(carol, id, "500").andExpect(status().isConflict());                // too late
        mvc.perform(post("/auctions/" + id + "/close").header("Authorization", bob))
                .andExpect(status().isForbidden());                            // not the seller
        mvc.perform(post("/auctions/" + id + "/close").header("Authorization", seller))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"))
                .andExpect(jsonPath("$.winningAmount").value(120.0));

        JsonNode result = json.readTree(mvc.perform(get("/auctions/" + id + "/result"))
                .andReturn().getResponse().getContentAsString());
        assertEquals(120.0, result.get("winningAmount").asDouble());
    }
}
