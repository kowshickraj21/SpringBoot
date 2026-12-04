package com.college.auction.repository;

import com.college.auction.entity.Bid;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BidRepository extends JpaRepository<Bid, Long> {

    // Bidding history, highest bid first
    List<Bid> findByAuctionIdOrderByBidAmountDesc(Long auctionId);

    // Highest bid for an auction
    Optional<Bid> findFirstByAuctionIdOrderByBidAmountDesc(Long auctionId);
}
