package com.example.auction.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Auction {

    public enum Status { OPEN, CLOSED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    @Column(length = 1000)
    private String description;

    private BigDecimal startingPrice;

    private BigDecimal currentPrice;

    private String highestBidder;

    private LocalDateTime endTime;

    @Enumerated(EnumType.STRING)
    private Status status = Status.OPEN;
}
