package com.example.auction.dto;

import com.example.auction.entity.AuctionStatus;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;

public final class AuctionDtos {
    private AuctionDtos() {}

    public record AuctionRequest(
            @NotBlank @Size(max = 180) String productTitle,
            @NotBlank @Size(max = 4000) String productDescription,
            @Size(max = 2048) String productImageUrl,
            @NotNull @DecimalMin(value = "0.01") @Digits(integer = 17, fraction = 2) BigDecimal startingPrice,
            @NotNull Instant startAt,
            @NotNull Instant endAt) {}

    public record AuctionResponse(
            Long id, String productTitle, String productDescription, String productImageUrl,
            BigDecimal startingPrice, BigDecimal currentHighestPrice,
            AuthDtos.UserResponse seller, AuthDtos.UserResponse highestBidder,
            AuthDtos.UserResponse winner, BigDecimal finalWinningAmount,
            Instant startAt, Instant endAt, AuctionStatus status, Instant createdAt) {}

    public record WinnerResponse(Long auctionId, AuctionStatus status, AuthDtos.UserResponse winner,
                                 BigDecimal winningAmount, boolean hasBids) {}
    public record AuctionResultResponse(Long auctionId, AuctionStatus status, BigDecimal startingPrice,
                                        BigDecimal finalWinningAmount, AuthDtos.UserResponse winner,
                                        long bidCount, Instant closedAt) {}
    public record DashboardResponse(long users, long auctions, long upcomingAuctions,
                                   long activeAuctions, long closedAuctions, long cancelledAuctions) {}
}
