package com.example.auction.dto;

import com.example.auction.entity.Bid;
import java.math.BigDecimal;
import java.time.Instant;

public record BidResponse(Long id, Long auctionId, Long bidderId, BigDecimal amount, Instant createdAt) {
    public static BidResponse from(Bid b) {
        return new BidResponse(b.getId(), b.getAuctionId(), b.getBidderId(), b.getAmount(), b.getCreatedAt());
    }
}
