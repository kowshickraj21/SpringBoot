package com.example.auction_platform.dto;

import com.example.auction_platform.model.AuctionStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record AuctionResponse(
        Long id,
        String title,
        Long sellerId,
        BigDecimal startingPrice,
        BigDecimal minIncrement,
        BigDecimal currentHighestBid,
        Long currentWinnerId,
        Instant startTime,
        Instant endTime,
        AuctionStatus status
) {}