package com.example.auction.service;

import com.example.auction.dto.*;
import com.example.auction.entity.*;
import com.example.auction.exception.ApiException;
import com.example.auction.repository.*;
import com.example.auction.security.AuthUserPrincipal;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;

@Service
public class BidService {
    private final AuctionRepository auctions;
    private final BidRepository bids;
    private final UserRepository users;
    private final DtoMapper mapper;

    public BidService(AuctionRepository auctions, BidRepository bids, UserRepository users, DtoMapper mapper) {
        this.auctions = auctions;
        this.bids = bids;
        this.users = users;
        this.mapper = mapper;
    }

    @Transactional
    public BidDtos.BidResponse place(Long auctionId, BidDtos.PlaceBidRequest request, AuthUserPrincipal principal) {
        Auction auction = auctions.findLockedById(auctionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Auction not found"));
        AppUser bidder = users.findById(principal.id())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Authenticated user no longer exists"));
        Instant now = Instant.now();
        if (auction.getSeller().getId().equals(bidder.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Sellers cannot bid on their own auctions");
        }
        if (auction.getStatus() == AuctionStatus.CANCELLED || auction.getStatus() == AuctionStatus.CLOSED) {
            throw new ApiException(HttpStatus.CONFLICT, "Auction is closed or cancelled and does not accept bids");
        }
        if (now.isBefore(auction.getStartAt())) {
            throw new ApiException(HttpStatus.CONFLICT, "Auction has not started yet");
        }
        if (!now.isBefore(auction.getEndAt())) {
            throw new ApiException(HttpStatus.CONFLICT, "Auction has ended and does not accept bids");
        }
        if (auction.getStatus() == AuctionStatus.UPCOMING) auction.setStatus(AuctionStatus.ACTIVE);
        if (auction.getStatus() != AuctionStatus.ACTIVE) {
            throw new ApiException(HttpStatus.CONFLICT, "Only active auctions accept bids");
        }
        if (request.amount().compareTo(auction.getCurrentHighestPrice()) <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Bid must be higher than the current highest price");
        }
        Bid bid = new Bid();
        bid.setAuction(auction);
        bid.setBidder(bidder);
        bid.setAmount(request.amount());
        auction.setCurrentHighestPrice(request.amount());
        auction.setHighestBidder(bidder);
        return mapper.bid(bids.save(bid));
    }

    @Transactional(readOnly = true)
    public PageResponse<BidDtos.BidResponse> auctionBids(Long auctionId, Pageable pageable) {
        if (!auctions.existsById(auctionId)) throw new ApiException(HttpStatus.NOT_FOUND, "Auction not found");
        return PageResponse.from(bids.findByAuctionIdOrderByCreatedAtDesc(auctionId, pageable).map(mapper::bid));
    }

    @Transactional(readOnly = true)
    public BidDtos.BidResponse highest(Long auctionId) {
        if (!auctions.existsById(auctionId)) throw new ApiException(HttpStatus.NOT_FOUND, "Auction not found");
        return bids.findFirstByAuctionIdOrderByAmountDesc(auctionId).map(mapper::bid)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No bids have been placed"));
    }

    @Transactional(readOnly = true)
    public PageResponse<BidDtos.BidResponse> myBids(Long userId, Pageable pageable) {
        return PageResponse.from(bids.findByBidderIdOrderByCreatedAtDesc(userId, pageable).map(mapper::bid));
    }
}
