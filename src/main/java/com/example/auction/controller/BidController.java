package com.example.auction.controller;

import com.example.auction.config.PageableFactory;
import com.example.auction.dto.*;
import com.example.auction.security.AuthUserPrincipal;
import com.example.auction.service.BidService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
public class BidController {
    private final BidService bids;
    private final PageableFactory pageableFactory;

    public BidController(BidService bids, PageableFactory pageableFactory) {
        this.bids = bids;
        this.pageableFactory = pageableFactory;
    }

    @Operation(summary = "Place a bid", description = "Authenticated users only. The bid must exceed the current price.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @PostMapping("/api/auctions/{id}/bids")
    public BidDtos.BidResponse place(@PathVariable Long id, @Valid @RequestBody BidDtos.PlaceBidRequest request,
                                     @AuthenticationPrincipal AuthUserPrincipal principal) {
        return bids.place(id, request, principal);
    }

    @Operation(summary = "Get auction bid history", description = "Public, newest bids first.")
    @GetMapping("/api/auctions/{id}/bids")
    public PageResponse<BidDtos.BidResponse> auctionBids(@PathVariable Long id,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return bids.auctionBids(id, pageableFactory.create(page, size, "createdAt", "desc"));
    }

    @Operation(summary = "Get auction highest bid", description = "Public.")
    @GetMapping("/api/auctions/{id}/highest-bid")
    public BidDtos.BidResponse highest(@PathVariable Long id) { return bids.highest(id); }

    @Operation(summary = "Get my bidding history", security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping("/api/bids/my-bids")
    public PageResponse<BidDtos.BidResponse> myBids(@AuthenticationPrincipal AuthUserPrincipal principal,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return bids.myBids(principal.id(), pageableFactory.create(page, size, "createdAt", "desc"));
    }
}
