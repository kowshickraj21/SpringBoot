package com.example.auction_platform.service;

import com.example.auction_platform.dto.AuctionResponse;
import com.example.auction_platform.dto.CreateAuctionRequest;
import com.example.auction_platform.dto.PlaceBidRequest;
import com.example.auction_platform.model.*;
import com.example.auction_platform.repository.AuctionItemRepository;
import com.example.auction_platform.repository.BidRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class AuctionService {

    private final AuctionItemRepository auctionItemRepository;
    private final BidRepository bidRepository;

    public AuctionService(AuctionItemRepository auctionItemRepository, BidRepository bidRepository) {
        this.auctionItemRepository = auctionItemRepository;
        this.bidRepository = bidRepository;
    }

    @Transactional
    public AuctionResponse createAuction(CreateAuctionRequest request) {
        if (!request.endTime().isAfter(request.startTime())) {
            throw new IllegalArgumentException("endTime must be after startTime");
        }

        Instant now = Instant.now();
        AuctionItem item = new AuctionItem();
        item.setTitle(request.title());
        item.setSellerId(request.sellerId());
        item.setStartingPrice(request.startingPrice());
        item.setMinIncrement(request.minIncrement());
        item.setCurrentHighestBid(request.startingPrice());
        item.setStartTime(request.startTime());
        item.setEndTime(request.endTime());
        item.setStatus(now.isBefore(request.startTime()) ? AuctionStatus.DRAFT : AuctionStatus.ACTIVE);

        AuctionItem saved = auctionItemRepository.save(item);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public AuctionResponse getAuction(Long auctionId) {
        AuctionItem item = findAuctionOrThrow(auctionId);
        return toResponse(item);
    }

    @Transactional(readOnly = true)
    public List<Bid> getBidHistory(Long auctionId) {
        findAuctionOrThrow(auctionId);
        return bidRepository.findByAuctionItemIdOrderByPlacedAtDesc(auctionId);
    }

    @Transactional
    public AuctionResponse placeBid(Long auctionId, PlaceBidRequest request) {
        AuctionItem item = findAuctionOrThrow(auctionId);
        Instant now = Instant.now();

        if (item.getStatus() != AuctionStatus.ACTIVE) {
            throw new IllegalStateException("Auction is not active");
        }
        if (now.isBefore(item.getStartTime()) || !now.isBefore(item.getEndTime())) {
            throw new IllegalStateException("Auction is outside active bidding window");
        }
        if (item.getSellerId().equals(request.bidderId())) {
            throw new IllegalArgumentException("Seller cannot bid on their own auction");
        }

        BigDecimal minimumRequired = (item.getCurrentWinnerId() == null)
                ? item.getStartingPrice()
                : item.getCurrentHighestBid().add(item.getMinIncrement());

        if (request.amount().compareTo(minimumRequired) < 0) {
            throw new IllegalArgumentException("Bid must be at least " + minimumRequired);
        }

        item.setCurrentHighestBid(request.amount());
        item.setCurrentWinnerId(request.bidderId());
        AuctionItem updated = auctionItemRepository.save(item);

        Bid bid = new Bid();
        bid.setAuctionItemId(auctionId);
        bid.setBidderId(request.bidderId());
        bid.setAmount(request.amount());
        bid.setPlacedAt(now);
        bid.setStatus(BidStatus.ACCEPTED);
        bidRepository.save(bid);

        return toResponse(updated);
    }

    private AuctionItem findAuctionOrThrow(Long auctionId) {
        return auctionItemRepository.findById(auctionId)
                .orElseThrow(() -> new NoSuchElementException("Auction not found: " + auctionId));
    }

    private AuctionResponse toResponse(AuctionItem item) {
        return new AuctionResponse(
                item.getId(),
                item.getTitle(),
                item.getSellerId(),
                item.getStartingPrice(),
                item.getMinIncrement(),
                item.getCurrentHighestBid(),
                item.getCurrentWinnerId(),
                item.getStartTime(),
                item.getEndTime(),
                item.getStatus()
        );
    }
}