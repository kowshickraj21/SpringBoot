package com.college.auction.service;

import com.college.auction.dto.BidRequest;
import com.college.auction.dto.BidResponse;
import com.college.auction.entity.Auction;
import com.college.auction.entity.AuctionStatus;
import com.college.auction.entity.Bid;
import com.college.auction.entity.User;
import com.college.auction.exception.BadRequestException;
import com.college.auction.exception.ResourceNotFoundException;
import com.college.auction.repository.AuctionRepository;
import com.college.auction.repository.BidRepository;
import com.college.auction.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class BidService {

    private final BidRepository bidRepository;
    private final AuctionRepository auctionRepository;
    private final UserRepository userRepository;

    public BidService(BidRepository bidRepository,
                      AuctionRepository auctionRepository,
                      UserRepository userRepository) {
        this.bidRepository = bidRepository;
        this.auctionRepository = auctionRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public BidResponse placeBid(Long auctionId, Long userId, BidRequest request) {

        // 1. Only registered users can bid
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Only registered users can place bids. No user found with id " + userId));

        // 2. Auction must exist (row is locked until this transaction finishes)
        Auction auction = auctionRepository.findByIdForUpdate(auctionId)
                .orElseThrow(() -> new ResourceNotFoundException("Auction not found with id " + auctionId));

        LocalDateTime now = LocalDateTime.now();

        // 3. Auction must be open
        if (auction.getStatus() == AuctionStatus.CLOSED || !now.isBefore(auction.getEndDate())) {
            throw new BadRequestException("Bidding is closed. This auction ended on " + auction.getEndDate());
        }
        if (now.isBefore(auction.getStartDate())) {
            throw new BadRequestException("This auction has not started yet. It starts on " + auction.getStartDate());
        }

        // 4. Bid must be higher than the current highest bid
        if (request.bidAmount().compareTo(auction.getCurrentHighestBid()) <= 0) {
            throw new BadRequestException("Your bid must be greater than the current highest bid of "
                    + auction.getCurrentHighestBid());
        }

        // 5. Save the bid and update the auction's highest bid
        Bid bid = bidRepository.save(new Bid(request.bidAmount(), now, user, auction));
        auction.setCurrentHighestBid(request.bidAmount());
        auctionRepository.save(auction);

        return toResponse(bid);
    }

    @Transactional(readOnly = true)
    public List<BidResponse> getBidHistory(Long auctionId) {
        checkAuctionExists(auctionId);
        return bidRepository.findByAuctionIdOrderByBidAmountDesc(auctionId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public BidResponse getHighestBid(Long auctionId) {
        checkAuctionExists(auctionId);
        Bid bid = bidRepository.findFirstByAuctionIdOrderByBidAmountDesc(auctionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No bids have been placed yet for auction " + auctionId));
        return toResponse(bid);
    }

    private void checkAuctionExists(Long auctionId) {
        if (!auctionRepository.existsById(auctionId)) {
            throw new ResourceNotFoundException("Auction not found with id " + auctionId);
        }
    }

    private BidResponse toResponse(Bid bid) {
        return new BidResponse(
                bid.getId(),
                bid.getBidAmount(),
                bid.getBidTime(),
                bid.getUser().getId(),
                bid.getUser().getName(),
                bid.getAuction().getId());
    }
}
