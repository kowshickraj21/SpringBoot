package com.example.auction_platform;

import com.example.auction_platform.dto.AuctionResponse;
import com.example.auction_platform.dto.CreateAuctionRequest;
import com.example.auction_platform.dto.PlaceBidRequest;
import com.example.auction_platform.model.AuctionStatus;
import com.example.auction_platform.service.AuctionScheduler;
import com.example.auction_platform.service.AuctionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class AuctionFlowIntegrationTest {

    @Autowired
    private AuctionService auctionService;

    @Autowired
    private AuctionScheduler auctionScheduler;

    @Test
    void shouldCreateAuctionAndAcceptValidBid() {
        Instant now = Instant.now();
        CreateAuctionRequest createReq = new CreateAuctionRequest(
                "Vintage Camera",
                1L,
                new BigDecimal("200.00"),
                new BigDecimal("25.00"),
                now.minusSeconds(60),
                now.plusSeconds(3600)
        );

        AuctionResponse created = auctionService.createAuction(createReq);
        assertEquals(AuctionStatus.ACTIVE, created.status());
        assertEquals(new BigDecimal("200.00"), created.currentHighestBid());

        AuctionResponse afterBid = auctionService.placeBid(
                created.id(),
                new PlaceBidRequest(2L, new BigDecimal("225.00"))
        );
        assertEquals(new BigDecimal("225.00"), afterBid.currentHighestBid());
        assertEquals(2L, afterBid.currentWinnerId());
        assertEquals(1, auctionService.getBidHistory(created.id()).size());
    }

    @Test
    void shouldRejectSellerBiddingOnOwnAuction() {
        Instant now = Instant.now();
        AuctionResponse created = auctionService.createAuction(new CreateAuctionRequest(
                "Laptop",
                10L,
                new BigDecimal("500.00"),
                new BigDecimal("50.00"),
                now.minusSeconds(60),
                now.plusSeconds(3600)
        ));

        assertThrows(IllegalArgumentException.class, () ->
                auctionService.placeBid(created.id(), new PlaceBidRequest(10L, new BigDecimal("550.00")))
        );
    }

    @Test
    void shouldCloseExpiredAuctions() {
        Instant now = Instant.now();
        AuctionResponse expired = auctionService.createAuction(new CreateAuctionRequest(
                "Flash Item",
                1L,
                new BigDecimal("50.00"),
                new BigDecimal("5.00"),
                now.minusSeconds(120),
                now.minusSeconds(5)
        ));

        auctionScheduler.closeExpiredAuctions();

        AuctionResponse fetched = auctionService.getAuction(expired.id());
        assertEquals(AuctionStatus.CLOSED, fetched.status());
    }
}