package com.example.auction.dto;

import jakarta.validation.constraints.NotBlank;

/** "username" may be either the username or the email. */
public record LoginRequest(@NotBlank String username, @NotBlank String password) {}
