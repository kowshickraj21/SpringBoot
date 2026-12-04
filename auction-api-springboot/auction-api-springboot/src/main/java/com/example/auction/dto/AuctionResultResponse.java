package com.example.auction.dto;

import com.example.auction.entity.AuctionStatus;
import java.math.BigDecimal;

public record AuctionResultResponse(Long auctionId, AuctionStatus status, Long winnerId, BigDecimal winningAmount) {}
