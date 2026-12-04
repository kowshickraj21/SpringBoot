package com.example.auction_platform.repository;

import com.example.auction_platform.model.AuctionItem;
import com.example.auction_platform.model.AuctionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface AuctionItemRepository extends JpaRepository<AuctionItem, Long> {
    List<AuctionItem> findByStatusAndEndTimeLessThanEqual(AuctionStatus status, Instant now);
}