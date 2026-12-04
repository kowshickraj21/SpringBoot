package com.example.auction.controller;

import com.example.auction.dto.CreateAuctionRequest;
import com.example.auction.dto.PlaceBidRequest;
import com.example.auction.model.Auction;
import com.example.auction.model.Bid;
import com.example.auction.service.AuctionService;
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
    public Auction create(@Valid @RequestBody CreateAuctionRequest request) {
        return auctionService.createAuction(request);
    }

    @GetMapping
    public List<Auction> getAll() {
        return auctionService.getAllAuctions();
    }

    @GetMapping("/{id}")
    public Auction getOne(@PathVariable Long id) {
        return auctionService.getAuction(id);
    }

    @PostMapping("/{id}/bids")
    @ResponseStatus(HttpStatus.CREATED)
    public Bid placeBid(@PathVariable Long id, @Valid @RequestBody PlaceBidRequest request) {
        return auctionService.placeBid(id, request);
    }

    @GetMapping("/{id}/bids")
    public List<Bid> getBids(@PathVariable Long id) {
        return auctionService.getBids(id);
    }

    @PutMapping("/{id}/close")
    public Auction close(@PathVariable Long id) {
        return auctionService.closeAuction(id);
    }
}
