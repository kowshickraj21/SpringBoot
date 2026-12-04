package com.example.auction.service;

import com.example.auction.dto.AuctionResponse;
import com.example.auction.dto.AuctionResultResponse;
import com.example.auction.dto.BidResponse;
import com.example.auction.dto.CreateAuctionRequest;
import com.example.auction.dto.PlaceBidRequest;
import com.example.auction.dto.UpdateAuctionRequest;
import com.example.auction.entity.Auction;
import com.example.auction.entity.AuctionStatus;
import com.example.auction.entity.Bid;
import com.example.auction.exception.ApiException;
import com.example.auction.repository.AuctionRepository;
import com.example.auction.repository.BidRepository;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuctionService {
    private final AuctionRepository auctions;
    private final BidRepository bids;

    public AuctionService(AuctionRepository auctions, BidRepository bids) {
        this.auctions = auctions;
        this.bids = bids;
    }

    @Transactional
    public AuctionResponse create(Long sellerId, CreateAuctionRequest req) {
        BigDecimal increment = req.minIncrement() == null ? BigDecimal.ONE : req.minIncrement();
        Auction a = new Auction(req.title(), req.description(), req.startingPrice(),
                increment, req.endTime(), sellerId);
        return toResponse(auctions.save(a));
    }

    @Transactional(readOnly = true)
    public List<AuctionResponse> search(String q, AuctionStatus status, Long sellerId,
                                        boolean openOnly, int page, int size) {
        Specification<Auction> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (q != null && !q.isBlank()) {
                p.add(cb.like(cb.lower(root.get("title")), "%" + q.toLowerCase() + "%"));
            }
            if (status != null) p.add(cb.equal(root.get("status"), status));
            if (sellerId != null) p.add(cb.equal(root.get("sellerId"), sellerId));
            if (openOnly) {
                p.add(cb.equal(root.get("status"), AuctionStatus.ACTIVE));
                p.add(cb.greaterThan(root.get("endTime"), Instant.now()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        PageRequest pr = PageRequest.of(page, size, Sort.by("endTime").ascending());
        return auctions.findAll(spec, pr).getContent().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public AuctionResponse get(Long id) {
        return toResponse(find(id));
    }

    @Transactional
    public AuctionResponse update(Long userId, Long id, UpdateAuctionRequest req) {
        Auction a = find(id);
        requireSeller(a, userId, "edit");
        if (bids.countByAuctionId(id) > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Cannot edit an auction that has bids");
        }
        if (req.title() != null) a.setTitle(req.title());
        if (req.description() != null) a.setDescription(req.description());
        return toResponse(a);
    }

    @Transactional
    public void cancel(Long userId, Long id) {
        Auction a = auctions.findByIdForUpdate(id).orElseThrow(this::notFound);
        requireSeller(a, userId, "cancel");
        if (a.getStatus() != AuctionStatus.ACTIVE) {
            throw new ApiException(HttpStatus.CONFLICT, "Auction is already " + a.getStatus().name().toLowerCase());
        }
        if (bids.countByAuctionId(id) > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Cannot cancel an auction that has bids");
        }
        a.setStatus(AuctionStatus.CANCELLED);
    }

    @Transactional
    public BidResponse placeBid(Long userId, Long auctionId, PlaceBidRequest req) {
        Auction a = auctions.findByIdForUpdate(auctionId).orElseThrow(this::notFound);

        if (a.getSellerId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Sellers cannot bid on their own auction");
        }
        if (!a.isOpen()) {
            throw new ApiException(HttpStatus.CONFLICT, "Auction is not open for bidding");
        }

        Optional<Bid> top = bids.findTopByAuctionIdOrderByAmountDesc(auctionId);
        BigDecimal minimum = top.map(b -> b.getAmount().add(a.getMinIncrement())).orElse(a.getStartingPrice());
        if (req.amount().compareTo(minimum) < 0) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Bid too low. Minimum allowed: " + minimum);
        }
        if (top.isPresent() && top.get().getBidderId().equals(userId)) {
            throw new ApiException(HttpStatus.CONFLICT, "You are already the highest bidder");
        }
        return BidResponse.from(bids.save(new Bid(auctionId, userId, req.amount())));
    }

    @Transactional(readOnly = true)
    public List<BidResponse> listBids(Long auctionId) {
        find(auctionId);
        return bids.findByAuctionIdOrderByAmountDesc(auctionId).stream().map(BidResponse::from).toList();
    }

    @Transactional
    public AuctionResultResponse close(Long userId, Long id) {
        Auction a = auctions.findByIdForUpdate(id).orElseThrow(this::notFound);
        requireSeller(a, userId, "close");
        if (a.getStatus() == AuctionStatus.CANCELLED) {
            throw new ApiException(HttpStatus.CONFLICT, "Auction was cancelled");
        }
        if (a.getStatus() == AuctionStatus.ACTIVE) {
            if (a.getEndTime().isAfter(Instant.now())) {
                throw new ApiException(HttpStatus.CONFLICT, "Auction has not ended yet");
            }
            a.setStatus(AuctionStatus.CLOSED);
        }
        return result(a);
    }

    @Transactional(readOnly = true)
    public AuctionResultResponse result(Long id) {
        Auction a = find(id);
        if (a.isOpen()) {
            throw new ApiException(HttpStatus.CONFLICT, "Auction is still running");
        }
        return result(a);
    }

    // ---- helpers ----

    private AuctionResultResponse result(Auction a) {
        Optional<Bid> top = bids.findTopByAuctionIdOrderByAmountDesc(a.getId());
        return new AuctionResultResponse(a.getId(), a.getStatus(),
                top.map(Bid::getBidderId).orElse(null), top.map(Bid::getAmount).orElse(null));
    }

    private AuctionResponse toResponse(Auction a) {
        Optional<Bid> top = bids.findTopByAuctionIdOrderByAmountDesc(a.getId());
        return AuctionResponse.from(a,
                top.map(Bid::getAmount).orElse(a.getStartingPrice()),
                bids.countByAuctionId(a.getId()),
                top.map(Bid::getBidderId).orElse(null));
    }

    private Auction find(Long id) {
        return auctions.findById(id).orElseThrow(this::notFound);
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "Auction not found");
    }

    private void requireSeller(Auction a, Long userId, String verb) {
        if (!a.getSellerId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the seller can " + verb + " this auction");
        }
    }
}
