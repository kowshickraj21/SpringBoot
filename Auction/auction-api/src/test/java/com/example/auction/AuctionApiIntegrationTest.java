package com.example.auction;

import com.example.auction.dto.*;
import com.example.auction.entity.*;
import com.example.auction.repository.*;
import com.example.auction.service.AuctionLifecycleService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuctionApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired UserRepository users;
    @Autowired AuctionRepository auctions;
    @Autowired BidRepository bids;
    @Autowired AuctionLifecycleService lifecycle;
    @Autowired PasswordEncoder passwordEncoder;

    @Test
    void registrationLoginDuplicateAndUnauthorizedRequests() throws Exception {
        String register = objectMapper.writeValueAsString(Map.of(
                "fullName", "Buyer One", "email", "buyer@example.com", "password", "secure-pass-123", "role", "BUYER"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(register))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("buyer@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist());
        AppUser saved = users.findByEmailIgnoreCase("buyer@example.com").orElseThrow();
        assertThat(passwordEncoder.matches("secure-pass-123", saved.getPassword())).isTrue();
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(register))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "buyer@example.com", "password", "secure-pass-123"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").isNotEmpty());
        mvc.perform(post("/api/auctions").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void sellerCanCreateAndPublicCanListAndRetrieveAuction() throws Exception {
        String sellerToken = registerAndLogin("seller@example.com", "SELLER");
        AuctionDtos.AuctionRequest request = new AuctionDtos.AuctionRequest("Phone", "A test phone", null,
                new BigDecimal("100.00"), Instant.now().minusSeconds(10), Instant.now().plusSeconds(3600));
        String body = objectMapper.writeValueAsString(request);
        String response = mvc.perform(post("/api/auctions").header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.productTitle").value("Phone"))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(response).get("id").asLong();
        mvc.perform(get("/api/auctions")).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(id));
        mvc.perform(get("/api/auctions/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.startingPrice").value(100.00));
    }

    @Test
    void validBidUpdatesHighestAndRejectsLowerAndSellerBids() throws Exception {
        String sellerToken = registerAndLogin("seller2@example.com", "SELLER");
        String buyerToken = registerAndLogin("buyer2@example.com", "BUYER");
        long auctionId = createAuction(sellerToken, "Camera", Instant.now().minusSeconds(5),
                Instant.now().plusSeconds(3600));
        mvc.perform(post("/api/auctions/{id}/bids", auctionId)
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":120.00}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/auctions/{id}/bids", auctionId)
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":120.00}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.amount").value(120.00));
        mvc.perform(post("/api/auctions/{id}/bids", auctionId)
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":110.00}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/auctions/{id}/highest-bid", auctionId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.amount").value(120.00));
        assertThat(bids.countByAuctionId(auctionId)).isEqualTo(1);
    }

    @Test
    void expiredAuctionRejectsBidsAndLifecycleClosesWithWinner() throws Exception {
        String sellerToken = registerAndLogin("seller3@example.com", "SELLER");
        String buyerToken = registerAndLogin("buyer3@example.com", "BUYER");
        long auctionId = createAuction(sellerToken, "Watch", Instant.now().minusSeconds(30),
                Instant.now().plusSeconds(3600));
        mvc.perform(post("/api/auctions/{id}/bids", auctionId)
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":150.00}"))
                .andExpect(status().isOk());

        Auction auction = auctions.findById(auctionId).orElseThrow();
        auction.setEndAt(Instant.now().minusSeconds(1));
        auctions.saveAndFlush(auction);

        mvc.perform(post("/api/auctions/{id}/bids", auctionId)
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":160.00}"))
                .andExpect(status().isConflict());
        lifecycle.processDueAuctions();
        Auction closed = auctions.findDetailedById(auctionId).orElseThrow();
        assertThat(closed.getStatus()).isEqualTo(AuctionStatus.CLOSED);
        assertThat(closed.getWinner().getEmail()).isEqualTo("buyer3@example.com");
        assertThat(closed.getFinalWinningAmount()).isEqualByComparingTo("150.00");
        mvc.perform(get("/api/auctions/{id}/winner", auctionId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.winner.email").value("buyer3@example.com"));
    }

    private String registerAndLogin(String email, String role) throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", role + " User", "email", email, "password", "secure-pass-123", "role", role))))
                .andExpect(status().isCreated());
        String response = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", "secure-pass-123"))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("accessToken").asText();
    }

    private long createAuction(String sellerToken, String title, Instant start, Instant end) throws Exception {
        AuctionDtos.AuctionRequest request = new AuctionDtos.AuctionRequest(title, "Auction description", null,
                new BigDecimal("100.00"), start, end);
        String response = mvc.perform(post("/api/auctions").header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }
}
