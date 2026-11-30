package com.innowise.academy.auth_service.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.KeyPair;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {

    private final KeyPair keyPair;

    @Value("${app.jwt.access-token-expiration-minutes}")
    private long accessTokenExpirationMinutes;

    @Value("${app.jwt.refresh-token-expiration-days}")
    private long refreshTokenExpirationDays;

    public JwtService(KeyPair keyPair) {
        this.keyPair = keyPair;
    }

    public String generateAccessToken(Long userId, String role) {
        Instant now = Instant.now();
        Instant expiration = now.plus(Duration.ofMinutes(accessTokenExpirationMinutes));

        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("role", role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiration))
                .signWith(keyPair.getPrivate())
                .compact();
    }

    public String generateRefreshToken(Long userId){
        Instant now = Instant.now();
        Instant expiration = now.plus(Duration.ofDays(refreshTokenExpirationDays));

        return Jwts.builder()
                .subject(String.valueOf(userId))
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiration))
                .signWith(keyPair.getPrivate())
                .compact();
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(keyPair.getPublic())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
