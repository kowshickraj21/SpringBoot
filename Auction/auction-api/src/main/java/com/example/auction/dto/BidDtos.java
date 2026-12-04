package com.example.auction.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;

public final class BidDtos {
    private BidDtos() {}

    public record PlaceBidRequest(
            @NotNull @DecimalMin(value = "0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount) {}

    public record BidResponse(Long id, Long auctionId, Long bidderId, String bidderName,
                              BigDecimal amount, Instant createdAt) {}
}
