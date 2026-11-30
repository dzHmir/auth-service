package com.innowise.academy.auth_service.service.impl;

import com.innowise.academy.auth_service.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.KeyPair;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtServiceImpl implements JwtService {

    private final KeyPair keyPair;

    @Value("${app.jwt.access-token-expiration-minutes}")
    private long accessTokenExpirationMinutes;

    @Value("${app.jwt.refresh-token-expiration-days}")
    private long refreshTokenExpirationDays;

    public JwtServiceImpl(KeyPair keyPair) {
        this.keyPair = keyPair;
    }

    @Override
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

    @Override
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

    @Override
    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(keyPair.getPublic())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
