package com.college.auction.dto;

// Password is never sent back to the client
public record UserResponse(Long id, String name, String email) {
}
