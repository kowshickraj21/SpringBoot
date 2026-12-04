package com.example.auction.dto;

import jakarta.validation.constraints.Size;

public record UpdateAuctionRequest(
        @Size(min = 1, max = 200) String title,
        @Size(max = 4000) String description) {}
