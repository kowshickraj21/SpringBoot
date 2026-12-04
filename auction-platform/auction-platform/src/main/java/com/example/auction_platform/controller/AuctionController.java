package com.example.auction_platform.controller;

import com.example.auction_platform.dto.AuctionResponse;
import com.example.auction_platform.dto.CreateAuctionRequest;
import com.example.auction_platform.dto.PlaceBidRequest;
import com.example.auction_platform.model.Bid;
import com.example.auction_platform.service.AuctionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/auctions")
public class AuctionController {

    private final AuctionService auctionService;

    public AuctionController(AuctionService auctionService) {
        this.auctionService = auctionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AuctionResponse createAuction(@Valid @RequestBody CreateAuctionRequest request) {
        return auctionService.createAuction(request);
    }

    @GetMapping("/{id}")
    public AuctionResponse getAuction(@PathVariable Long id) {
        return auctionService.getAuction(id);
    }

    @GetMapping("/{id}/bids")
    public List<Bid> getBidHistory(@PathVariable Long id) {
        return auctionService.getBidHistory(id);
    }

    @PostMapping("/{id}/bids")
    public AuctionResponse placeBid(@PathVariable Long id, @Valid @RequestBody PlaceBidRequest request) {
        return auctionService.placeBid(id, request);
    }
}