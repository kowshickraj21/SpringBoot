package com.example.auction.repository;

import com.example.auction.entity.Bid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface BidRepository extends JpaRepository<Bid, Long> {
    @EntityGraph(attributePaths = {"bidder"})
    Page<Bid> findByAuctionIdOrderByCreatedAtDesc(Long auctionId, Pageable pageable);

    @EntityGraph(attributePaths = {"auction", "bidder"})
    Page<Bid> findByBidderIdOrderByCreatedAtDesc(Long bidderId, Pageable pageable);

    @EntityGraph(attributePaths = {"bidder"})
    Optional<Bid> findFirstByAuctionIdOrderByAmountDesc(Long auctionId);

    long countByAuctionId(Long auctionId);
}
