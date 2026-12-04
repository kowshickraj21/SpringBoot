package com.college.auction.config;

import com.college.auction.entity.Auction;
import com.college.auction.entity.AuctionStatus;
import com.college.auction.entity.Bid;
import com.college.auction.entity.User;
import com.college.auction.repository.AuctionRepository;
import com.college.auction.repository.BidRepository;
import com.college.auction.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// Inserts sample data on startup (only when the database is empty)
@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final AuctionRepository auctionRepository;
    private final BidRepository bidRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository,
                           AuctionRepository auctionRepository,
                           BidRepository bidRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.auctionRepository = auctionRepository;
        this.bidRepository = bidRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0 || auctionRepository.count() > 0) {
            return; // data already there
        }

        // ----- Users (password for everyone: password123) -----
        User alice = userRepository.save(new User("Alice", "alice@example.com", passwordEncoder.encode("password123")));
        User bob = userRepository.save(new User("Bob", "bob@example.com", passwordEncoder.encode("password123")));
        User charlie = userRepository.save(new User("Charlie", "charlie@example.com", passwordEncoder.encode("password123")));

        LocalDateTime now = LocalDateTime.now();

        // ----- Active auctions -----
        Auction camera = createAuction("Vintage Camera",
                "1960s film camera in working condition", "100.00",
                now.minusDays(1), now.plusDays(3), AuctionStatus.ACTIVE);

        Auction laptop = createAuction("Gaming Laptop",
                "Used for one year, 16GB RAM, RTX graphics", "500.00",
                now.minusHours(5), now.plusDays(5), AuctionStatus.ACTIVE);

        createAuction("Antique Wooden Chair",
                "Hand-carved teak wood chair", "50.00",
                now, now.plusDays(7), AuctionStatus.ACTIVE);

        // ----- Auction whose end date has already passed -----
        // It is still saved as ACTIVE; the scheduler (or the next GET) will mark it CLOSED
        // and the highest bidder (Bob) will be shown as the winner.
        Auction watch = createAuction("Classic Wrist Watch",
                "Mechanical wrist watch, leather strap", "200.00",
                now.minusDays(5), now.minusHours(2), AuctionStatus.ACTIVE);

        // ----- Sample bids -----
        placeSampleBid(camera, bob, "120.00", now.minusHours(20));
        placeSampleBid(camera, charlie, "150.00", now.minusHours(10));
        placeSampleBid(laptop, alice, "550.00", now.minusHours(2));
        placeSampleBid(watch, alice, "220.00", now.minusDays(3));
        placeSampleBid(watch, bob, "260.00", now.minusDays(1));

        System.out.println(">>> Sample data inserted (3 users, 4 auctions, 5 bids)");
    }

    private Auction createAuction(String itemName, String description, String price,
                                  LocalDateTime start, LocalDateTime end, AuctionStatus status) {
        Auction auction = new Auction();
        auction.setItemName(itemName);
        auction.setDescription(description);
        auction.setStartingPrice(new BigDecimal(price));
        auction.setCurrentHighestBid(new BigDecimal(price));
        auction.setStartDate(start);
        auction.setEndDate(end);
        auction.setStatus(status);
        return auctionRepository.save(auction);
    }

    private void placeSampleBid(Auction auction, User user, String amount, LocalDateTime time) {
        Bid bid = new Bid(new BigDecimal(amount), time, user, auction);
        bidRepository.save(bid);
        auction.setCurrentHighestBid(new BigDecimal(amount));
        auctionRepository.save(auction);
    }
}
