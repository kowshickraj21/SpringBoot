package com.example.auction.dto;

import com.example.auction.entity.Auction;
import com.example.auction.entity.AuctionStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record AuctionResponse(
        Long id,
        String title,
        String description,
        BigDecimal startingPrice,
        BigDecimal minIncrement,
        AuctionStatus status,
        Long sellerId,
        Instant endTime,
        Instant createdAt,
        BigDecimal currentPrice,
        long bidCount,
        Long highestBidderId,
        boolean open) {

    public static AuctionResponse from(Auction a, BigDecimal currentPrice, long bidCount, Long highestBidderId) {
        return new AuctionResponse(a.getId(), a.getTitle(), a.getDescription(), a.getStartingPrice(),
                a.getMinIncrement(), a.getStatus(), a.getSellerId(), a.getEndTime(), a.getCreatedAt(),
                currentPrice, bidCount, highestBidderId, a.isOpen());
    }
}
