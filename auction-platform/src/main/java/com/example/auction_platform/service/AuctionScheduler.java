package com.example.auction_platform.service;

import com.example.auction_platform.model.AuctionItem;
import com.example.auction_platform.model.AuctionStatus;
import com.example.auction_platform.repository.AuctionItemRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class AuctionScheduler {

    private final AuctionItemRepository auctionItemRepository;

    public AuctionScheduler(AuctionItemRepository auctionItemRepository) {
        this.auctionItemRepository = auctionItemRepository;
    }

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void closeExpiredAuctions() {
        Instant now = Instant.now();
        List<AuctionItem> expiredAuctions =
                auctionItemRepository.findByStatusAndEndTimeLessThanEqual(AuctionStatus.ACTIVE, now);

        for (AuctionItem item : expiredAuctions) {
            item.setStatus(AuctionStatus.CLOSED);
            auctionItemRepository.save(item);
        }
    }
}