package com.college.auction.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BidResponse(
        Long id,
        BigDecimal bidAmount,
        LocalDateTime bidTime,
        Long userId,
        String userName,
        Long auctionId) {
}
