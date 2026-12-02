package com.innowise.academy.auth_service.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class JwtServiceImplTest {

  private static final long ACCESS_TOKEN_EXPIRATION_MINUTES = 15L;
  private static final long REFRESH_TOKEN_EXPIRATION_DAYS = 7L;
  private static final long CLOCK_SKEW_TOLERANCE_MILLIS = 5_000L;

  private JwtServiceImpl jwtService;
  private KeyPair keyPair;

  @BeforeEach
  void setUp() throws NoSuchAlgorithmException {
    keyPair = KeyPairGenerator.getInstance("RSA").generateKeyPair();

    jwtService = new JwtServiceImpl(keyPair);
    ReflectionTestUtils.setField(
        jwtService, "accessTokenExpirationMinutes", ACCESS_TOKEN_EXPIRATION_MINUTES);
    ReflectionTestUtils.setField(
        jwtService, "refreshTokenExpirationDays", REFRESH_TOKEN_EXPIRATION_DAYS);
  }

  @Test
  void generateAccessToken_shouldContainSubjectRoleAndExpiration_whenCalled() {
    Long userId = 1L;
    String role = "ADMIN";
    Instant beforeGeneration = Instant.now();

    String token = jwtService.generateAccessToken(userId, role);
    Claims claims = jwtService.parseClaims(token);

    Instant expectedExpiration =
        beforeGeneration.plusSeconds(ACCESS_TOKEN_EXPIRATION_MINUTES * 60);

    assertEquals(String.valueOf(userId), claims.getSubject());
    assertEquals(role, claims.get("role"));
    assertTrue(
        Math.abs(claims.getExpiration().getTime() - expectedExpiration.toEpochMilli())
            < CLOCK_SKEW_TOLERANCE_MILLIS);
  }

  @Test
  void generateRefreshToken_shouldNotContainRoleClaim_whenCalled() {
    Long userId = 1L;
    Instant beforeGeneration = Instant.now();

    String token = jwtService.generateRefreshToken(userId);
    Claims claims = jwtService.parseClaims(token);

    Instant expectedExpiration =
        beforeGeneration.plus(Duration.ofDays(REFRESH_TOKEN_EXPIRATION_DAYS));

    assertEquals(String.valueOf(userId), claims.getSubject());
    assertNull(claims.get("role"));
    assertTrue(
        Math.abs(claims.getExpiration().getTime() - expectedExpiration.toEpochMilli())
            < CLOCK_SKEW_TOLERANCE_MILLIS);
  }

  @Test
  void parseClaims_shouldReturnClaims_whenTokenSignedWithSameKeyPair() {
    String token = jwtService.generateAccessToken(42L, "USER");

    Claims claims = jwtService.parseClaims(token);

    assertEquals("42", claims.getSubject());
    assertEquals("USER", claims.get("role"));
  }

  @Test
  void parseClaims_shouldThrowJwtException_whenTokenSignedWithDifferentKeyPair()
      throws NoSuchAlgorithmException {
    KeyPair foreignKeyPair = KeyPairGenerator.getInstance("RSA").generateKeyPair();

    String foreignToken =
        Jwts.builder()
            .subject("1")
            .issuedAt(new Date())
            .expiration(Date.from(Instant.now().plusSeconds(60)))
            .signWith(foreignKeyPair.getPrivate())
            .compact();

    assertThrows(JwtException.class, () -> jwtService.parseClaims(foreignToken));
  }

  @Test
  void parseClaims_shouldThrowJwtException_whenTokenIsMalformed() {
    String malformedToken = "not-a-valid-jwt";

    assertThrows(JwtException.class, () -> jwtService.parseClaims(malformedToken));
  }

  @Test
  void parseClaims_shouldThrowJwtException_whenTokenIsExpired() {
    String expiredToken =
        Jwts.builder()
            .subject("1")
            .issuedAt(Date.from(Instant.now().minusSeconds(120)))
            .expiration(Date.from(Instant.now().minusSeconds(60)))
            .signWith(keyPair.getPrivate())
            .compact();

    assertThrows(JwtException.class, () -> jwtService.parseClaims(expiredToken));
  }

  @Test
  void generateAccessToken_shouldProduceDifferentTokens_fromRefreshToken() {
    Long userId = 1L;

    String accessToken = jwtService.generateAccessToken(userId, "USER");
    String refreshToken = jwtService.generateRefreshToken(userId);

    assertFalse(accessToken.equals(refreshToken));
  }
}
