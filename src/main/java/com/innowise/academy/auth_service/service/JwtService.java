package com.innowise.academy.auth_service.service;

import io.jsonwebtoken.Claims;

public interface JwtService {

    String generateAccessToken(Long userId, String role);

    String generateRefreshToken(Long userId);

    Claims parseClaims(String token);
}
