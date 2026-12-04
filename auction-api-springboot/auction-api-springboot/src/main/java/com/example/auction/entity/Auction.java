package com.example.auction.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "auctions")
public class Auction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 4000)
    private String description = "";

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal startingPrice;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal minIncrement;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AuctionStatus status = AuctionStatus.ACTIVE;

    @Column(nullable = false)
    private Long sellerId;

    @Column(nullable = false)
    private Instant endTime;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected Auction() {}

    public Auction(String title, String description, BigDecimal startingPrice,
                   BigDecimal minIncrement, Instant endTime, Long sellerId) {
        this.title = title;
        this.description = description == null ? "" : description;
        this.startingPrice = startingPrice;
        this.minIncrement = minIncrement;
        this.endTime = endTime;
        this.sellerId = sellerId;
    }

    public boolean isOpen() {
        return status == AuctionStatus.ACTIVE && endTime.isAfter(Instant.now());
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getStartingPrice() { return startingPrice; }
    public BigDecimal getMinIncrement() { return minIncrement; }
    public AuctionStatus getStatus() { return status; }
    public void setStatus(AuctionStatus status) { this.status = status; }
    public Long getSellerId() { return sellerId; }
    public Instant getEndTime() { return endTime; }
    public void setEndTime(Instant endTime) { this.endTime = endTime; }
    public Instant getCreatedAt() { return createdAt; }
}
