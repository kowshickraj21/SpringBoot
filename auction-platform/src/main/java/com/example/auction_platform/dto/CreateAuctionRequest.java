package com.example.auction_platform.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;

public record CreateAuctionRequest(
        @NotBlank String title,
        @NotNull Long sellerId,
        @NotNull @DecimalMin("0.01") BigDecimal startingPrice,
        @NotNull @DecimalMin("0.01") BigDecimal minIncrement,
        @NotNull Instant startTime,
        @NotNull Instant endTime
) {}