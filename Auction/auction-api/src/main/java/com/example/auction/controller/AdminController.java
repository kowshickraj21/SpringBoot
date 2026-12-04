package com.example.auction.controller;

import com.example.auction.config.PageableFactory;
import com.example.auction.dto.*;
import com.example.auction.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@SecurityRequirement(name = "bearerAuth")
public class AdminController {
    private final AdminService admin;
    private final PageableFactory pageableFactory;

    public AdminController(AdminService admin, PageableFactory pageableFactory) {
        this.admin = admin;
        this.pageableFactory = pageableFactory;
    }

    @Operation(summary = "Get admin dashboard", description = "Admin only.")
    @GetMapping("/dashboard")
    public AuctionDtos.DashboardResponse dashboard() { return admin.dashboard(); }

    @Operation(summary = "List all auctions", description = "Admin only.")
    @GetMapping("/auctions")
    public PageResponse<AuctionDtos.AuctionResponse> auctions(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return admin.auctions(pageableFactory.create(page, size, "createdAt", "desc"));
    }

    @Operation(summary = "List all users", description = "Admin only; never returns passwords.")
    @GetMapping("/users")
    public PageResponse<AuthDtos.UserResponse> users(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return admin.users(pageableFactory.create(page, size, "id", "asc"));
    }
}
