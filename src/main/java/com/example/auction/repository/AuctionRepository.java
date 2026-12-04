package com.example.auction.repository;

import com.example.auction.entity.Auction;
import com.example.auction.entity.AuctionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AuctionRepository extends JpaRepository<Auction, Long> {
    @EntityGraph(attributePaths = {"seller", "highestBidder", "winner"})
    Page<Auction> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"seller", "highestBidder", "winner"})
    Optional<Auction> findDetailedById(Long id);

    @EntityGraph(attributePaths = {"seller", "highestBidder", "winner"})
    Page<Auction> findByProductTitleContainingIgnoreCase(String title, Pageable pageable);

    @EntityGraph(attributePaths = {"seller", "highestBidder", "winner"})
    Page<Auction> findByStatus(AuctionStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"seller", "highestBidder", "winner"})
    Page<Auction> findBySellerId(Long sellerId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Auction a where a.id = :id")
    Optional<Auction> findLockedById(@Param("id") Long id);

    List<Auction> findByStatusAndStartAtLessThanEqual(AuctionStatus status, Instant time);
    List<Auction> findByStatusAndEndAtLessThanEqual(AuctionStatus status, Instant time);
    long countByStatus(AuctionStatus status);
}
