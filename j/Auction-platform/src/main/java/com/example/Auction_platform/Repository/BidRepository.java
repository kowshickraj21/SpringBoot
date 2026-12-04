package com.example.Auction_platform.repository;

import com.example.Auction_platform.model.Bid;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BidRepository extends JpaRepository<Bid, Long> {
    List<Bid> findByAuctionItemIdOrderByAmountDesc(Long auctionItemId);
}