package com.example.Auction_platform.controller;

import com.example.Auction_platform.model.AuctionItem;
import com.example.Auction_platform.model.Bid;
import com.example.Auction_platform.service.AuctionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auctions")
public class AuctionController {

    private final AuctionService auctionService;

    public AuctionController(AuctionService auctionService) {
        this.auctionService = auctionService;
    }

    @PostMapping
    public ResponseEntity<AuctionItem> createAuction(@Valid @RequestBody AuctionItem item) {
        return ResponseEntity.ok(auctionService.createAuction(item));
    }

    @GetMapping
    public ResponseEntity<List<AuctionItem>> getAllAuctions() {
        return ResponseEntity.ok(auctionService.getAllAuctions());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AuctionItem> getAuction(@PathVariable Long id) {
        return ResponseEntity.ok(auctionService.getAuctionById(id));
    }

    @PostMapping("/{id}/bids")
    public ResponseEntity<?> placeBid(@PathVariable Long id, @RequestBody Map<String, Object> payload) {
        try {
            String bidderName = payload.get("bidderName").toString();
            BigDecimal amount = new BigDecimal(payload.get("amount").toString());
            Bid savedBid = auctionService.placeBid(id, bidderName, amount);
            return ResponseEntity.ok(savedBid);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/{id}/bids")
    public ResponseEntity<List<Bid>> getBids(@PathVariable Long id) {
        return ResponseEntity.ok(auctionService.getBidHistory(id));
    }
}