package com.example.auction.repository;

import com.example.auction.entity.Bid;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BidRepository extends JpaRepository<Bid, Long> {
    Optional<Bid> findTopByAuctionIdOrderByAmountDesc(Long auctionId);

    List<Bid> findByAuctionIdOrderByAmountDesc(Long auctionId);

    long countByAuctionId(Long auctionId);
}
