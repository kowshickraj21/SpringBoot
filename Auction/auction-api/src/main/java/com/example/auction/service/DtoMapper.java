package com.example.auction.service;

import com.example.auction.dto.*;
import com.example.auction.entity.*;
import org.springframework.stereotype.Component;

@Component
public class DtoMapper {
    public AuthDtos.UserResponse user(AppUser user) {
        return user == null ? null : new AuthDtos.UserResponse(user.getId(), user.getFullName(),
                user.getEmail(), user.getRole(), user.getCreatedAt());
    }

    public AuctionDtos.AuctionResponse auction(Auction auction) {
        return new AuctionDtos.AuctionResponse(auction.getId(), auction.getProductTitle(),
                auction.getProductDescription(), auction.getProductImageUrl(), auction.getStartingPrice(),
                auction.getCurrentHighestPrice(), user(auction.getSeller()), user(auction.getHighestBidder()),
                user(auction.getWinner()), auction.getFinalWinningAmount(), auction.getStartAt(),
                auction.getEndAt(), auction.getStatus(), auction.getCreatedAt());
    }

    public BidDtos.BidResponse bid(Bid bid) {
        return new BidDtos.BidResponse(bid.getId(), bid.getAuction().getId(), bid.getBidder().getId(),
                bid.getBidder().getFullName(), bid.getAmount(), bid.getCreatedAt());
    }
}
