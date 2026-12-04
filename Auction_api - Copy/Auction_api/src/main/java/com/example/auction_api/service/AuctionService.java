package com.example.auction_api.service;

import com.example.auction_api.entity.Auction;
import com.example.auction_api.repository.AuctionRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class AuctionService {

    private final AuctionRepository auctionRepository;

    public AuctionService(AuctionRepository auctionRepository) {
        this.auctionRepository = auctionRepository;
    }

    // Get all auctions
    public List<Auction> getAllAuctions() {
        return auctionRepository.findAll();
    }

    // Get auction by ID
    public Optional<Auction> getAuctionById(Long id) {
        return auctionRepository.findById(id);
    }

    // Create auction
    public Auction createAuction(Auction auction) {
        return auctionRepository.save(auction);
    }

    // Update auction
    public Auction updateAuction(Long id, Auction auction) {
        auction.setId(id);
        return auctionRepository.save(auction);
    }

    // Delete auction
    public void deleteAuction(Long id) {
        auctionRepository.deleteById(id);
    }
}