package com.example.auction.service;

import com.example.auction.dto.CreateAuctionRequest;
import com.example.auction.dto.PlaceBidRequest;
import com.example.auction.model.Auction;
import com.example.auction.model.Bid;
import com.example.auction.repository.AuctionRepository;
import com.example.auction.repository.BidRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AuctionService {

    private final AuctionRepository auctionRepository;
    private final BidRepository bidRepository;

    public AuctionService(AuctionRepository auctionRepository, BidRepository bidRepository) {
        this.auctionRepository = auctionRepository;
        this.bidRepository = bidRepository;
    }

    @Transactional
    public Auction createAuction(CreateAuctionRequest req) {
        Auction auction = Auction.builder()
                .title(req.title())
                .description(req.description())
                .startingPrice(req.startingPrice())
                .currentPrice(req.startingPrice())
                .endTime(req.endTime())
                .status(Auction.Status.OPEN)
                .build();
        return auctionRepository.save(auction);
    }

    public List<Auction> getAllAuctions() {
        return auctionRepository.findAll();
    }

    public Auction getAuction(Long id) {
        return auctionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Auction not found: " + id));
    }

    @Transactional
    public Bid placeBid(Long auctionId, PlaceBidRequest req) {
        Auction auction = getAuction(auctionId);

        if (auction.getStatus() != Auction.Status.OPEN || !LocalDateTime.now().isBefore(auction.getEndTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Auction is closed");
        }
        if (req.amount().compareTo(auction.getCurrentPrice()) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Bid must be higher than current price: " + auction.getCurrentPrice());
        }

        auction.setCurrentPrice(req.amount());
        auction.setHighestBidder(req.bidderName());
        auctionRepository.save(auction);

        Bid bid = Bid.builder()
                .auctionId(auctionId)
                .bidderName(req.bidderName())
                .amount(req.amount())
                .bidTime(LocalDateTime.now())
                .build();
        return bidRepository.save(bid);
    }

    public List<Bid> getBids(Long auctionId) {
        getAuction(auctionId); // ensures the auction exists
        return bidRepository.findByAuctionIdOrderByAmountDesc(auctionId);
    }

    @Transactional
    public Auction closeAuction(Long id) {
        Auction auction = getAuction(id);
        auction.setStatus(Auction.Status.CLOSED);
        return auctionRepository.save(auction);
    }
}
