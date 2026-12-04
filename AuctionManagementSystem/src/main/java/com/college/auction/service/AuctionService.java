package com.college.auction.service;

import com.college.auction.dto.AuctionRequest;
import com.college.auction.dto.AuctionResponse;
import com.college.auction.entity.Auction;
import com.college.auction.entity.AuctionStatus;
import com.college.auction.entity.Bid;
import com.college.auction.exception.BadRequestException;
import com.college.auction.exception.ResourceNotFoundException;
import com.college.auction.repository.AuctionRepository;
import com.college.auction.repository.BidRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class AuctionService {

    private final AuctionRepository auctionRepository;
    private final BidRepository bidRepository;

    public AuctionService(AuctionRepository auctionRepository, BidRepository bidRepository) {
        this.auctionRepository = auctionRepository;
        this.bidRepository = bidRepository;
    }

    @Transactional
    public AuctionResponse createAuction(AuctionRequest request) {
        LocalDateTime start = request.startDate() != null ? request.startDate() : LocalDateTime.now();
        validateDates(start, request.endDate());

        Auction auction = new Auction();
        auction.setItemName(request.itemName().trim());
        auction.setDescription(request.description());
        auction.setStartingPrice(request.startingPrice());
        auction.setCurrentHighestBid(request.startingPrice()); // no bids yet
        auction.setStartDate(start);
        auction.setEndDate(request.endDate());
        auction.setStatus(AuctionStatus.ACTIVE);

        return toResponse(auctionRepository.save(auction));
    }

    @Transactional
    public List<AuctionResponse> getAllAuctions() {
        closeExpiredAuctions(); // make sure statuses are up to date
        return auctionRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public AuctionResponse getAuctionById(Long id) {
        Auction auction = findAuction(id);
        return toResponse(auction);
    }

    @Transactional
    public AuctionResponse updateAuction(Long id, AuctionRequest request) {
        Auction auction = findAuction(id);

        if (auction.getStatus() == AuctionStatus.CLOSED) {
            throw new BadRequestException("A closed auction cannot be updated");
        }

        LocalDateTime start = request.startDate() != null ? request.startDate() : auction.getStartDate();
        validateDates(start, request.endDate());

        boolean hasBids = bidRepository.findFirstByAuctionIdOrderByBidAmountDesc(id).isPresent();
        boolean priceChanged = auction.getStartingPrice().compareTo(request.startingPrice()) != 0;

        if (hasBids && priceChanged) {
            throw new BadRequestException("Starting price cannot be changed after bids have been placed");
        }
        if (priceChanged) {
            auction.setStartingPrice(request.startingPrice());
            auction.setCurrentHighestBid(request.startingPrice());
        }

        auction.setItemName(request.itemName().trim());
        auction.setDescription(request.description());
        auction.setStartDate(start);
        auction.setEndDate(request.endDate());

        return toResponse(auctionRepository.save(auction));
    }

    @Transactional
    public void deleteAuction(Long id) {
        Auction auction = auctionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Auction not found with id " + id));
        auctionRepository.delete(auction); // its bids are deleted too (cascade)
    }

    // Runs automatically every 60 seconds and closes auctions whose end date has passed
    @Scheduled(fixedRate = 60000)
    @Transactional
    public void closeExpiredAuctions() {
        List<Auction> expired = auctionRepository
                .findByStatusAndEndDateBefore(AuctionStatus.ACTIVE, LocalDateTime.now());
        for (Auction auction : expired) {
            auction.setStatus(AuctionStatus.CLOSED);
        }
        auctionRepository.saveAll(expired);
    }

    // ---------- helpers ----------

    // Finds an auction and closes it right away if its end date has passed
    private Auction findAuction(Long id) {
        Auction auction = auctionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Auction not found with id " + id));

        if (auction.getStatus() == AuctionStatus.ACTIVE && !LocalDateTime.now().isBefore(auction.getEndDate())) {
            auction.setStatus(AuctionStatus.CLOSED);
            auction = auctionRepository.save(auction);
        }
        return auction;
    }

    private void validateDates(LocalDateTime start, LocalDateTime end) {
        if (!end.isAfter(start)) {
            throw new BadRequestException("End date must be after the start date");
        }
    }

    private AuctionResponse toResponse(Auction auction) {
        Long winnerId = null;
        String winnerName = null;

        // The winner is the highest bidder, declared only once the auction is CLOSED
        if (auction.getStatus() == AuctionStatus.CLOSED) {
            Optional<Bid> highest = bidRepository.findFirstByAuctionIdOrderByBidAmountDesc(auction.getId());
            if (highest.isPresent()) {
                winnerId = highest.get().getUser().getId();
                winnerName = highest.get().getUser().getName();
            }
        }

        return new AuctionResponse(
                auction.getId(),
                auction.getItemName(),
                auction.getDescription(),
                auction.getStartingPrice(),
                auction.getCurrentHighestBid(),
                auction.getStartDate(),
                auction.getEndDate(),
                auction.getStatus(),
                winnerId,
                winnerName);
    }
}
