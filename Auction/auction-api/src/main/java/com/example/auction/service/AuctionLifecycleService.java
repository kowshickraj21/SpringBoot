package com.example.auction.service;

import com.example.auction.entity.*;
import com.example.auction.repository.AuctionRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.stream.Stream;

@Service
public class AuctionLifecycleService {
    private final AuctionRepository auctions;

    public AuctionLifecycleService(AuctionRepository auctions) {
        this.auctions = auctions;
    }

    @Scheduled(fixedDelayString = "${app.auction.scheduler-delay-ms:5000}")
    @Transactional
    public void processDueAuctions() {
        Instant now = Instant.now();
        var dueIds = Stream.concat(
                auctions.findByStatusAndStartAtLessThanEqual(AuctionStatus.UPCOMING, now).stream().map(Auction::getId),
                auctions.findByStatusAndEndAtLessThanEqual(AuctionStatus.ACTIVE, now).stream().map(Auction::getId))
                .distinct().toList();
        for (Long id : dueIds) {
            auctions.findLockedById(id).ifPresent(auction -> {
                if (auction.getStatus() == AuctionStatus.UPCOMING && !auction.getStartAt().isAfter(now)
                        && auction.getEndAt().isAfter(now)) {
                    auction.setStatus(AuctionStatus.ACTIVE);
                }
                if ((auction.getStatus() == AuctionStatus.ACTIVE || auction.getStatus() == AuctionStatus.UPCOMING)
                        && !auction.getEndAt().isAfter(now)) {
                    auction.setStatus(AuctionStatus.CLOSED);
                    auction.setWinner(auction.getHighestBidder());
                    auction.setFinalWinningAmount(auction.getHighestBidder() == null
                            ? null : auction.getCurrentHighestPrice());
                }
            });
        }
    }
}
