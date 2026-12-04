package com.example.auction_platform.repository;

import com.example.auction_platform.model.Bid;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BidRepository extends JpaRepository<Bid, Long> {
    List<Bid> findByAuctionItemIdOrderByPlacedAtDesc(Long auctionItemId);
}