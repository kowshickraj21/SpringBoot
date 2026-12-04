package com.example.auction.service;

import com.example.auction.dto.AuthDtos;
import com.example.auction.entity.*;
import com.example.auction.exception.ApiException;
import com.example.auction.repository.UserRepository;
import com.example.auction.security.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final DtoMapper mapper;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtService jwtService, DtoMapper mapper) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.mapper = mapper;
    }

    @Transactional
    public AuthDtos.UserResponse register(AuthDtos.RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        Role role = request.role() == null ? Role.BUYER : request.role();
        if (role == Role.ADMIN) throw new ApiException(HttpStatus.BAD_REQUEST, "ADMIN role cannot be self-assigned");
        AppUser user = new AppUser();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(role);
        return mapper.user(users.save(user));
    }

    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));
        AppUser user = users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        AuthUserPrincipal principal = new AuthUserPrincipal(user.getId(), user.getEmail(), user.getRole());
        return new AuthDtos.AuthResponse(jwtService.generateToken(principal), "Bearer",
                jwtService.getExpirationSeconds(), mapper.user(user));
    }
}
