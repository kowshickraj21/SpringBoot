package com.example.Auction_platform.repository;

import com.example.Auction_platform.model.AuctionItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AuctionItemRepository extends JpaRepository<AuctionItem, Long> {
    List<AuctionItem> findByStatus(String status);
}