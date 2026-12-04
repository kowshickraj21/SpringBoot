package com.example.auction_api.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestController {

    @GetMapping("/")
    public String home() {
        return "Auction API is running successfully!";
    }

    @GetMapping("/health")
    public String health() {
        return "Application is healthy!";
    }
}