package com.example.auction.controller;

import com.example.auction.config.PageableFactory;
import com.example.auction.dto.*;
import com.example.auction.entity.AuctionStatus;
import com.example.auction.security.AuthUserPrincipal;
import com.example.auction.service.AuctionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auctions")
public class AuctionController {
    private final AuctionService auctions;
    private final PageableFactory pageableFactory;

    public AuctionController(AuctionService auctions, PageableFactory pageableFactory) {
        this.auctions = auctions;
        this.pageableFactory = pageableFactory;
    }

    @Operation(summary = "Create an auction", security = @SecurityRequirement(name = "bearerAuth"))
    @PostMapping
    public ResponseEntity<AuctionDtos.AuctionResponse> create(@Valid @RequestBody AuctionDtos.AuctionRequest request,
                                                               @AuthenticationPrincipal AuthUserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(auctions.create(request, principal));
    }

    @Operation(summary = "List auctions", description = "Public. Results can be paginated and sorted by price, endingTime, createdAt, title, or id.")
    @GetMapping
    public PageResponse<AuctionDtos.AuctionResponse> list(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {
        return auctions.list(null, null, null, pageableFactory.create(page, size, sortBy, direction));
    }

    @Operation(summary = "Search auctions by product title", description = "Public, case-insensitive title search.")
    @GetMapping("/search")
    public PageResponse<AuctionDtos.AuctionResponse> search(@RequestParam String keyword,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy, @RequestParam(defaultValue = "desc") String direction) {
        if (keyword.isBlank()) throw new com.example.auction.exception.ApiException(HttpStatus.BAD_REQUEST, "keyword must not be blank");
        return auctions.list(keyword.trim(), null, null, pageableFactory.create(page, size, sortBy, direction));
    }

    @Operation(summary = "Filter auctions by status", description = "Public.")
    @GetMapping("/status/{status}")
    public PageResponse<AuctionDtos.AuctionResponse> byStatus(@PathVariable AuctionStatus status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy, @RequestParam(defaultValue = "desc") String direction) {
        return auctions.list(null, status, null, pageableFactory.create(page, size, sortBy, direction));
    }

    @Operation(summary = "List auctions by seller", description = "Public.")
    @GetMapping("/seller/{sellerId}")
    public PageResponse<AuctionDtos.AuctionResponse> bySeller(@PathVariable Long sellerId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy, @RequestParam(defaultValue = "desc") String direction) {
        return auctions.list(null, null, sellerId, pageableFactory.create(page, size, sortBy, direction));
    }

    @Operation(summary = "Get auction details", description = "Public.")
    @GetMapping("/{id}")
    public AuctionDtos.AuctionResponse get(@PathVariable Long id) { return auctions.get(id); }

    @Operation(summary = "Update an auction", description = "Seller or admin; seller must own it, and bidding must not have started.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @PutMapping("/{id}")
    public AuctionDtos.AuctionResponse update(@PathVariable Long id,
            @Valid @RequestBody AuctionDtos.AuctionRequest request,
            @AuthenticationPrincipal AuthUserPrincipal principal) {
        return auctions.update(id, request, principal);
    }

    @Operation(summary = "Delete an auction", description = "Seller or admin; only auctions without bids can be deleted.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @AuthenticationPrincipal AuthUserPrincipal principal) {
        auctions.delete(id, principal);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Cancel an auction", description = "Seller or admin; auctions with bids cannot be cancelled.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @PutMapping("/{id}/cancel")
    public AuctionDtos.AuctionResponse cancel(@PathVariable Long id,
            @AuthenticationPrincipal AuthUserPrincipal principal) {
        return auctions.cancel(id, principal);
    }

    @Operation(summary = "Get auction winner", description = "Available after the auction closes.")
    @GetMapping("/{id}/winner")
    public AuctionDtos.WinnerResponse winner(@PathVariable Long id) { return auctions.winner(id); }

    @Operation(summary = "Get auction result", description = "Available after the auction closes.")
    @GetMapping("/{id}/result")
    public AuctionDtos.AuctionResultResponse result(@PathVariable Long id) { return auctions.result(id); }
}
