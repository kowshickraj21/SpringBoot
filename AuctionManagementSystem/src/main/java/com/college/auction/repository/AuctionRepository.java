package com.college.auction.repository;

import com.college.auction.entity.Auction;
import com.college.auction.entity.AuctionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AuctionRepository extends JpaRepository<Auction, Long> {

    // Auctions that are still ACTIVE but whose end date has passed
    List<Auction> findByStatusAndEndDateBefore(AuctionStatus status, LocalDateTime time);

    // Locks the row so two people cannot place conflicting bids at the same moment
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Auction a WHERE a.id = :id")
    Optional<Auction> findByIdForUpdate(@Param("id") Long id);
}
