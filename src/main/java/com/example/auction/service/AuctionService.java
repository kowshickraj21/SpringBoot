package com.example.auction.service;

import com.example.auction.model.*;
import com.example.auction.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AuctionService {
    private final AuctionRepository auctions;
    private final BidRepository bids;
    private final UserRepository users;

    public AuctionService(AuctionRepository auctions, BidRepository bids, UserRepository users) {
        this.auctions = auctions; this.bids = bids; this.users = users;
    }

    public List<Auction> allAuctions() {
        List<Auction> result = auctions.findAllByOrderByCreatedAtDesc();
        result.forEach(this::refreshStatus);
        return result;
    }
    public List<Auction> myAuctions(String username) {
        List<Auction> result = auctions.findBySellerUsernameOrderByCreatedAtDesc(username);
        result.forEach(this::refreshStatus);
        return result;
    }
    public Auction getAuction(Long id) {
        Auction auction = auctions.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Auction not found"));
        refreshStatus(auction);
        return auction;
    }

    private void refreshStatus(Auction auction) {
        if ("CANCELLED".equals(auction.getStatus()) || "CLOSED".equals(auction.getStatus())) return;
        LocalDateTime now = LocalDateTime.now();
        String currentStatus = now.isBefore(auction.getStartTime()) ? "UPCOMING"
            : now.isBefore(auction.getEndTime()) ? "LIVE" : "CLOSED";
        if (!currentStatus.equals(auction.getStatus())) {
            auction.setStatus(currentStatus);
            if ("CLOSED".equals(currentStatus)) {
                List<Bid> allBids = bids.findByAuctionIdOrderByAmountDesc(auction.getId());
                if (!allBids.isEmpty()) auction.setWinner(allBids.get(0).getBidder());
            }
            auctions.save(auction);
        }
    }
    public List<Bid> bidsFor(Long id) { return bids.findByAuctionIdOrderByAmountDesc(id); }

    public void createAuction(Auction auction, String username) {
        if (auction.getStartTime() == null || auction.getEndTime() == null ||
            !auction.getEndTime().isAfter(auction.getStartTime()) ||
            !auction.getStartTime().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Choose a future start time and an end time after the start time.");
        }
        if (auction.getStartingPrice() == null || auction.getStartingPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Starting price must be greater than zero.");
        }
        auction.setCurrentPrice(auction.getStartingPrice());
        auction.setSeller(users.findByUsername(username).orElseThrow());
        auction.setStatus("UPCOMING");
        auctions.save(auction);
    }

    @Transactional
    public void placeBid(Long auctionId, BigDecimal amount, String username) {
        Auction auction = auctions.findById(auctionId)
            .orElseThrow(() -> new IllegalArgumentException("Auction not found"));
        AppUser bidder = users.findByUsername(username).orElseThrow();
        LocalDateTime now = LocalDateTime.now();
        if (auction.getSeller().getId().equals(bidder.getId()))
            throw new IllegalArgumentException("You cannot bid on your own auction.");
        if (now.isBefore(auction.getStartTime()) || !now.isBefore(auction.getEndTime()))
            throw new IllegalArgumentException("This auction is not currently live.");
        if (amount == null || amount.compareTo(auction.getCurrentPrice()) <= 0)
            throw new IllegalArgumentException("Your bid must be higher than the current price.");
        Bid bid = new Bid();
        bid.setAuction(auction); bid.setBidder(bidder); bid.setAmount(amount);
        bids.save(bid);
        auction.setCurrentPrice(amount);
        auction.setStatus("LIVE");
        auctions.save(auction);
    }

    @Transactional
    public void closeAuction(Long auctionId, String username) {
        Auction auction = getAuction(auctionId);
        if (!auction.getSeller().getUsername().equals(username))
            throw new IllegalArgumentException("Only the seller can close this auction.");
        auction.setStatus("CLOSED");
        List<Bid> allBids = bids.findByAuctionIdOrderByAmountDesc(auctionId);
        if (!allBids.isEmpty()) auction.setWinner(allBids.get(0).getBidder());
        auctions.save(auction);
    }
}
