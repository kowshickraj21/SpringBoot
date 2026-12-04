package com.example.Auction_platform.service;

import com.example.Auction_platform.model.AuctionItem;
import com.example.Auction_platform.model.Bid;
import com.example.Auction_platform.repository.AuctionItemRepository;
import com.example.Auction_platform.repository.BidRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AuctionService {

    private final AuctionItemRepository itemRepository;
    private final BidRepository bidRepository;

    public AuctionService(AuctionItemRepository itemRepository, BidRepository bidRepository) {
        this.itemRepository = itemRepository;
        this.bidRepository = bidRepository;
    }

    public AuctionItem createAuction(AuctionItem item) {
        if (item.getCurrentHighestBid() == null) {
            item.setCurrentHighestBid(item.getStartingPrice());
        }
        if (item.getEndTime() == null) {
            item.setEndTime(LocalDateTime.now().plusHours(24)); // Default 24h auction
        }
        item.setStatus("OPEN");
        return itemRepository.save(item);
    }

    public List<AuctionItem> getAllAuctions() {
        return itemRepository.findAll();
    }

    public AuctionItem getAuctionById(Long id) {
        return itemRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Auction item not found with id: " + id));
    }

    @Transactional
    public Bid placeBid(Long itemId, String bidderName, BigDecimal amount) {
        AuctionItem item = getAuctionById(itemId);

        if (!"OPEN".equalsIgnoreCase(item.getStatus()) || LocalDateTime.now().isAfter(item.getEndTime())) {
            throw new RuntimeException("This auction is already closed.");
        }

        if (amount.compareTo(item.getCurrentHighestBid()) <= 0) {
            throw new RuntimeException("Bid must be higher than current highest bid: " + item.getCurrentHighestBid());
        }

        item.setCurrentHighestBid(amount);
        itemRepository.save(item);

        Bid bid = new Bid();
        bid.setBidderName(bidderName);
        bid.setAmount(amount);
        bid.setAuctionItem(item);
        return bidRepository.save(bid);
    }

    public List<Bid> getBidHistory(Long itemId) {
        return bidRepository.findByAuctionItemIdOrderByAmountDesc(itemId);
    }
}