// auth/service/AuthService.java
package com.ticketbook.auth.service;


import com.ticketbook.auth.dto.AuthDtos.*;
import com.ticketbook.auth.entity.*;
import com.ticketbook.auth.repository.*;

import com.ticketbook.common.exception.ConflictException;
import com.ticketbook.common.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class AuthService {

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authManager;
    private final JwtService jwt;
    private final Duration refreshTtl;
    private final SecureRandom random = new SecureRandom();

    public AuthService(UserRepository users, RefreshTokenRepository refreshTokens,
                       PasswordEncoder encoder, AuthenticationManager authManager, JwtService jwt,
                       @Value("${app.jwt.refresh-ttl-days}") long refreshDays) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.encoder = encoder;
        this.authManager = authManager;
        this.jwt = jwt;
        this.refreshTtl = Duration.ofDays(refreshDays);
    }

    @Transactional
    public UserResponse register(RegisterRequest req) {
        String email = req.email().toLowerCase().trim();
        if (users.existsByEmail(email)) {
            throw new ConflictException("Email already registered");
        }
        // Public signup always creates CUSTOMER. Admins are created separately.
        User saved = users.save(new User(req.name().trim(), email, encoder.encode(req.password()), Role.CUSTOMER));
        return toResponse(saved);
    }

    @Transactional
    public TokenResponse login(LoginRequest req) {
        // Throws BadCredentialsException on failure (handled globally -> 401)
        authManager.authenticate(new UsernamePasswordAuthenticationToken(
                req.email().toLowerCase().trim(), req.password()));
        User user = users.findByEmail(req.email().toLowerCase().trim()).orElseThrow();
        return issueTokens(user);
    }

    @Transactional
    public TokenResponse refresh(String rawToken) {
        RefreshToken stored = refreshTokens.findByTokenHash(hash(rawToken))
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));
        if (stored.isRevoked() || stored.isExpired()) {
            throw new BadCredentialsException("Refresh token expired or revoked");
        }
        stored.revoke(); // rotation: each refresh token is single-use
        return issueTokens(stored.getUser());
    }

    @Transactional
    public void logout(String rawToken) {
        refreshTokens.findByTokenHash(hash(rawToken)).ifPresent(RefreshToken::revoke);
    }

    private TokenResponse issueTokens(User user) {
        byte[] bytes = new byte[48];
        random.nextBytes(bytes);
        String rawRefresh = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        refreshTokens.save(new RefreshToken(user, hash(rawRefresh), Instant.now().plus(refreshTtl)));
        return new TokenResponse(jwt.generateAccessToken(user), rawRefresh, "Bearer", jwt.accessTtlSeconds());
    }

    // Only the hash is stored, so a DB leak doesn't leak usable refresh tokens
    private String hash(String raw) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private UserResponse toResponse(User u) {
        return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getRole().name());
    }
}