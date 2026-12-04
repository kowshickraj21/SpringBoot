package com.example.auction.controller;

import com.example.auction.dto.AuctionResponse;
import com.example.auction.dto.AuctionResultResponse;
import com.example.auction.dto.BidResponse;
import com.example.auction.dto.CreateAuctionRequest;
import com.example.auction.dto.PlaceBidRequest;
import com.example.auction.dto.UpdateAuctionRequest;
import com.example.auction.entity.AuctionStatus;
import com.example.auction.service.AuctionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auctions")
public class AuctionController {
    private final AuctionService service;

    public AuctionController(AuctionService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AuctionResponse create(@AuthenticationPrincipal Long userId,
                                  @Valid @RequestBody CreateAuctionRequest req) {
        return service.create(userId, req);
    }

    @GetMapping
    public List<AuctionResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) AuctionStatus status,
            @RequestParam(required = false) Long sellerId,
            @RequestParam(defaultValue = "false") boolean openOnly,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.search(q, status, sellerId, openOnly, page, size);
    }

    @GetMapping("/{id}")
    public AuctionResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PatchMapping("/{id}")
    public AuctionResponse update(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                                  @Valid @RequestBody UpdateAuctionRequest req) {
        return service.update(userId, id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        service.cancel(userId, id);
    }

    @PostMapping("/{id}/bids")
    @ResponseStatus(HttpStatus.CREATED)
    public BidResponse placeBid(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                                @Valid @RequestBody PlaceBidRequest req) {
        return service.placeBid(userId, id, req);
    }

    @GetMapping("/{id}/bids")
    public List<BidResponse> bids(@PathVariable Long id) {
        return service.listBids(id);
    }

    @PostMapping("/{id}/close")
    public AuctionResultResponse close(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return service.close(userId, id);
    }

    @GetMapping("/{id}/result")
    public AuctionResultResponse result(@PathVariable Long id) {
        return service.result(id);
    }
}
