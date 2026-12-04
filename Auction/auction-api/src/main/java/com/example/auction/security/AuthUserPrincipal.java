package com.example.auction.security;

import com.example.auction.entity.Role;

public record AuthUserPrincipal(Long id, String email, Role role) {}
