package com.example.auction.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "auctions")
public class Auction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 180)
    private String productTitle;

    @Column(nullable = false, length = 4000)
    private String productDescription;

    @Column(length = 2048)
    private String productImageUrl;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal startingPrice;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal currentHighestPrice;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_id", nullable = false, foreignKey = @ForeignKey(name = "fk_auction_seller"))
    private AppUser seller;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "highest_bidder_id", foreignKey = @ForeignKey(name = "fk_auction_highest_bidder"))
    private AppUser highestBidder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "winner_id", foreignKey = @ForeignKey(name = "fk_auction_winner"))
    private AppUser winner;

    @Column(precision = 19, scale = 2)
    private BigDecimal finalWinningAmount;

    @Column(nullable = false)
    private Instant startAt;

    @Column(nullable = false)
    private Instant endAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AuctionStatus status;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "auction")
    @OrderBy("createdAt DESC")
    private List<Bid> bids = new ArrayList<>();

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        currentHighestPrice = startingPrice;
        if (status == null) status = startAt.isAfter(createdAt) ? AuctionStatus.UPCOMING : AuctionStatus.ACTIVE;
    }

    public Long getId() { return id; }
    public String getProductTitle() { return productTitle; }
    public void setProductTitle(String productTitle) { this.productTitle = productTitle; }
    public String getProductDescription() { return productDescription; }
    public void setProductDescription(String productDescription) { this.productDescription = productDescription; }
    public String getProductImageUrl() { return productImageUrl; }
    public void setProductImageUrl(String productImageUrl) { this.productImageUrl = productImageUrl; }
    public BigDecimal getStartingPrice() { return startingPrice; }
    public void setStartingPrice(BigDecimal startingPrice) { this.startingPrice = startingPrice; }
    public BigDecimal getCurrentHighestPrice() { return currentHighestPrice; }
    public void setCurrentHighestPrice(BigDecimal currentHighestPrice) { this.currentHighestPrice = currentHighestPrice; }
    public AppUser getSeller() { return seller; }
    public void setSeller(AppUser seller) { this.seller = seller; }
    public AppUser getHighestBidder() { return highestBidder; }
    public void setHighestBidder(AppUser highestBidder) { this.highestBidder = highestBidder; }
    public AppUser getWinner() { return winner; }
    public void setWinner(AppUser winner) { this.winner = winner; }
    public BigDecimal getFinalWinningAmount() { return finalWinningAmount; }
    public void setFinalWinningAmount(BigDecimal finalWinningAmount) { this.finalWinningAmount = finalWinningAmount; }
    public Instant getStartAt() { return startAt; }
    public void setStartAt(Instant startAt) { this.startAt = startAt; }
    public Instant getEndAt() { return endAt; }
    public void setEndAt(Instant endAt) { this.endAt = endAt; }
    public AuctionStatus getStatus() { return status; }
    public void setStatus(AuctionStatus status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public List<Bid> getBids() { return bids; }
}
