package com.example.auction.controller;

import com.example.auction.config.PageableFactory;
import com.example.auction.dto.*;
import com.example.auction.exception.ApiException;
import com.example.auction.repository.UserRepository;
import com.example.auction.security.AuthUserPrincipal;
import com.example.auction.service.DtoMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserRepository users;
    private final DtoMapper mapper;
    private final PageableFactory pageableFactory;

    public UserController(UserRepository users, DtoMapper mapper, PageableFactory pageableFactory) {
        this.users = users;
        this.mapper = mapper;
        this.pageableFactory = pageableFactory;
    }

    @Operation(summary = "Get the current user profile", security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping("/me")
    public AuthDtos.UserResponse me(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return users.findById(principal.id()).map(mapper::user)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }

    @Operation(summary = "List users", description = "Admin only; passwords are never included.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping
    public PageResponse<AuthDtos.UserResponse> list(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = pageableFactory.create(page, size, "id", "asc");
        return PageResponse.from(users.findAll(pageable).map(mapper::user));
    }
}
