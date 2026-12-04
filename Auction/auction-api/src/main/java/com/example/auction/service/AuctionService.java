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
public class AuctionService {
    private final AuctionRepository auctions;
    private final BidRepository bids;
    private final UserRepository users;
    private final DtoMapper mapper;

    public AuctionService(AuctionRepository auctions, BidRepository bids, UserRepository users, DtoMapper mapper) {
        this.auctions = auctions;
        this.bids = bids;
        this.users = users;
        this.mapper = mapper;
    }

    @Transactional
    public AuctionDtos.AuctionResponse create(AuctionDtos.AuctionRequest request, AuthUserPrincipal principal) {
        validateTimes(request.startAt(), request.endAt());
        if (!request.endAt().isAfter(Instant.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Auction end time must be in the future");
        }
        Auction auction = new Auction();
        apply(auction, request);
        auction.setSeller(user(principal.id()));
        auction.setCurrentHighestPrice(request.startingPrice());
        auction.setStatus(request.startAt().isAfter(Instant.now()) ? AuctionStatus.UPCOMING : AuctionStatus.ACTIVE);
        return mapper.auction(auctions.save(auction));
    }

    @Transactional(readOnly = true)
    public PageResponse<AuctionDtos.AuctionResponse> list(String keyword, AuctionStatus status, Long sellerId,
                                                          Pageable pageable) {
        Page<Auction> page;
        if (keyword != null) page = auctions.findByProductTitleContainingIgnoreCase(keyword, pageable);
        else if (status != null) page = auctions.findByStatus(status, pageable);
        else if (sellerId != null) page = auctions.findBySellerId(sellerId, pageable);
        else page = auctions.findAll(pageable);
        return PageResponse.from(page.map(mapper::auction));
    }

    @Transactional(readOnly = true)
    public AuctionDtos.AuctionResponse get(Long id) {
        return mapper.auction(findDetailed(id));
    }

    @Transactional
    public AuctionDtos.AuctionResponse update(Long id, AuctionDtos.AuctionRequest request,
                                               AuthUserPrincipal principal) {
        validateTimes(request.startAt(), request.endAt());
        Auction auction = findLocked(id);
        assertOwnerOrAdmin(auction, principal);
        if (auction.getStatus() != AuctionStatus.UPCOMING || !auction.getStartAt().isAfter(Instant.now())
                || bids.countByAuctionId(id) > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Auction can only be updated before bidding starts");
        }
        if (!request.endAt().isAfter(Instant.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Auction end time must be in the future");
        }
        apply(auction, request);
        auction.setCurrentHighestPrice(request.startingPrice());
        auction.setStatus(request.startAt().isAfter(Instant.now()) ? AuctionStatus.UPCOMING : AuctionStatus.ACTIVE);
        return mapper.auction(auction);
    }

    @Transactional
    public void delete(Long id, AuthUserPrincipal principal) {
        Auction auction = findLocked(id);
        assertOwnerOrAdmin(auction, principal);
        if (bids.countByAuctionId(id) > 0 || auction.getStatus() == AuctionStatus.CLOSED) {
            throw new ApiException(HttpStatus.CONFLICT, "Auction with bids or a closed auction cannot be deleted");
        }
        auctions.delete(auction);
    }

    @Transactional
    public AuctionDtos.AuctionResponse cancel(Long id, AuthUserPrincipal principal) {
        Auction auction = findLocked(id);
        assertOwnerOrAdmin(auction, principal);
        if (auction.getStatus() == AuctionStatus.CLOSED || auction.getStatus() == AuctionStatus.CANCELLED) {
            throw new ApiException(HttpStatus.CONFLICT, "Auction is already closed or cancelled");
        }
        if (bids.countByAuctionId(id) > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "An auction with bids cannot be cancelled");
        }
        auction.setStatus(AuctionStatus.CANCELLED);
        return mapper.auction(auction);
    }

    @Transactional(readOnly = true)
    public AuctionDtos.WinnerResponse winner(Long id) {
        Auction auction = findDetailed(id);
        if (auction.getStatus() != AuctionStatus.CLOSED) {
            throw new ApiException(HttpStatus.CONFLICT, "Winner is available after the auction closes");
        }
        return new AuctionDtos.WinnerResponse(id, auction.getStatus(), mapper.user(auction.getWinner()),
                auction.getFinalWinningAmount(), bids.countByAuctionId(id) > 0);
    }

    @Transactional(readOnly = true)
    public AuctionDtos.AuctionResultResponse result(Long id) {
        Auction auction = findDetailed(id);
        if (auction.getStatus() != AuctionStatus.CLOSED) {
            throw new ApiException(HttpStatus.CONFLICT, "Auction result is available after the auction closes");
        }
        return new AuctionDtos.AuctionResultResponse(id, auction.getStatus(), auction.getStartingPrice(),
                auction.getFinalWinningAmount(), mapper.user(auction.getWinner()),
                bids.countByAuctionId(id), auction.getEndAt());
    }

    private Auction findDetailed(Long id) {
        return auctions.findDetailedById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Auction not found"));
    }

    private Auction findLocked(Long id) {
        return auctions.findLockedById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Auction not found"));
    }

    private AppUser user(Long id) {
        return users.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private void assertOwnerOrAdmin(Auction auction, AuthUserPrincipal principal) {
        if (principal.role() != Role.ADMIN && !auction.getSeller().getId().equals(principal.id())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the auction seller or an admin may perform this action");
        }
    }

    private void validateTimes(Instant startAt, Instant endAt) {
        if (startAt == null || endAt == null || !endAt.isAfter(startAt)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Auction end time must be after its start time");
        }
    }

    private void apply(Auction auction, AuctionDtos.AuctionRequest request) {
        auction.setProductTitle(request.productTitle().trim());
        auction.setProductDescription(request.productDescription().trim());
        auction.setProductImageUrl(request.productImageUrl());
        auction.setStartingPrice(request.startingPrice());
        auction.setStartAt(request.startAt());
        auction.setEndAt(request.endAt());
    }
}
