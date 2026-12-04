package com.college.auction.dto;

import com.college.auction.entity.AuctionStatus;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// winnerId / winnerName only appear once the auction is CLOSED and has at least one bid
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AuctionResponse(
        Long id,
        String itemName,
        String description,
        BigDecimal startingPrice,
        BigDecimal currentHighestBid,
        LocalDateTime startDate,
        LocalDateTime endDate,
        AuctionStatus status,
        Long winnerId,
        String winnerName) {
}
