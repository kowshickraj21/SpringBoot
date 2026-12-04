package com.example.auction.service;

import com.example.auction.dto.*;
import com.example.auction.entity.Auction;
import com.example.auction.repository.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {
    private final UserRepository users;
    private final AuctionRepository auctions;
    private final DtoMapper mapper;

    public AdminService(UserRepository users, AuctionRepository auctions, DtoMapper mapper) {
        this.users = users;
        this.auctions = auctions;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public AuctionDtos.DashboardResponse dashboard() {
        return new AuctionDtos.DashboardResponse(users.count(), auctions.count(),
                auctions.countByStatus(com.example.auction.entity.AuctionStatus.UPCOMING),
                auctions.countByStatus(com.example.auction.entity.AuctionStatus.ACTIVE),
                auctions.countByStatus(com.example.auction.entity.AuctionStatus.CLOSED),
                auctions.countByStatus(com.example.auction.entity.AuctionStatus.CANCELLED));
    }

    @Transactional(readOnly = true)
    public PageResponse<AuthDtos.UserResponse> users(Pageable pageable) {
        return PageResponse.from(users.findAll(pageable).map(mapper::user));
    }

    @Transactional(readOnly = true)
    public PageResponse<AuctionDtos.AuctionResponse> auctions(Pageable pageable) {
        return PageResponse.from(auctions.findAll(pageable).map(mapper::auction));
    }
}
