package com.example.auction.controller;

import com.example.auction.model.Auction;
import com.example.auction.service.AuctionService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;

@Controller
public class AuctionController {
    private final AuctionService service;
    public AuctionController(AuctionService service) { this.service = service; }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("auctions", service.allAuctions());
        return "index";
    }

    @GetMapping("/auctions/new")
    public String newAuction(Model model) {
        model.addAttribute("auction", new Auction());
        return "auction-form";
    }

    @PostMapping("/auctions")
    public String create(@ModelAttribute Auction auction, Authentication auth,
                         RedirectAttributes redirect) {
        try {
            service.createAuction(auction, auth.getName());
            redirect.addFlashAttribute("success", "Auction created successfully.");
            return "redirect:/";
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/auctions/new";
        }
    }

    @GetMapping("/auctions/{id}")
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        Auction auction = service.getAuction(id);
        model.addAttribute("auction", auction);
        model.addAttribute("bids", service.bidsFor(id));
        model.addAttribute("isSeller", auction.getSeller().getUsername().equals(auth.getName()));
        return "auction-detail";
    }

    @PostMapping("/auctions/{id}/bid")
    public String bid(@PathVariable Long id, @RequestParam BigDecimal amount,
                      Authentication auth, RedirectAttributes redirect) {
        try {
            service.placeBid(id, amount, auth.getName());
            redirect.addFlashAttribute("success", "Your bid was placed.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/auctions/" + id;
    }

    @PostMapping("/auctions/{id}/close")
    public String close(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        try {
            service.closeAuction(id, auth.getName());
            redirect.addFlashAttribute("success", "Auction closed.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/auctions/" + id;
    }

    @GetMapping("/my-auctions")
    public String mine(Authentication auth, Model model) {
        model.addAttribute("auctions", service.myAuctions(auth.getName()));
        return "my-auctions";
    }
}
