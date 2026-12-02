package com.innowise.academy.auth_service.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.innowise.academy.auth_service.client.UserServiceClient;
import com.innowise.academy.auth_service.dto.request.LoginRequestDto;
import com.innowise.academy.auth_service.dto.request.RegisterRequestDto;
import com.innowise.academy.auth_service.dto.request.UserServiceCreateRequestDto;
import com.innowise.academy.auth_service.dto.response.TokenResponseDto;
import com.innowise.academy.auth_service.dto.response.UserServiceResponseDto;
import com.innowise.academy.auth_service.entity.CredentialEntity;
import com.innowise.academy.auth_service.entity.Role;
import com.innowise.academy.auth_service.exception.InvalidCredentialsException;
import com.innowise.academy.auth_service.exception.UsernameTakenException;
import com.innowise.academy.auth_service.mapper.CredentialMapper;
import com.innowise.academy.auth_service.repository.CredentialRepository;
import com.innowise.academy.auth_service.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
public class AuthServiceImplTest {

  @Mock private CredentialRepository credentialRepository;

  @Mock private CredentialMapper credentialMapper;

  @Mock private PasswordEncoder passwordEncoder;

  @Mock private JwtService jwtService;

  @Mock private UserServiceClient userServiceClient;

  private AuthServiceImpl authService;

  @BeforeEach
  void setUp() {
    authService =
        new AuthServiceImpl(
            credentialRepository, credentialMapper, passwordEncoder, jwtService, userServiceClient);
  }

  @Test
  void login_shouldReturnTokens_whenCredentialsAreValid() {
    LoginRequestDto dto = new LoginRequestDto("john", "password123");

    CredentialEntity credentialEntity = new CredentialEntity();
    credentialEntity.setUserId(1L);
    credentialEntity.setUsername("john");
    credentialEntity.setPasswordHash("hashed-password");
    credentialEntity.setRole(Role.USER);

    when(credentialRepository.findByUsername("john")).thenReturn(Optional.of(credentialEntity));
    when(passwordEncoder.matches("password123", "hashed-password")).thenReturn(true);
    when(jwtService.generateAccessToken(1L, "USER")).thenReturn("access-token");
    when(jwtService.generateRefreshToken(1L)).thenReturn("refresh-token");

    TokenResponseDto result = authService.login(dto);

    assertEquals("access-token", result.accessToken());
    assertEquals("refresh-token", result.refreshToken());
  }

  @Test
  void login_shouldThrowInvalidCredentials_whenUserNotFound() {
    LoginRequestDto dto = new LoginRequestDto("ghost", "password123");

    when(credentialRepository.findByUsername("ghost")).thenReturn(Optional.empty());

    assertThrows(InvalidCredentialsException.class, () -> authService.login(dto));

    verifyNoInteractions(passwordEncoder, jwtService);
  }

  @Test
  void login_shouldThrowInvalidCredentials_whenPasswordIsWrong() {
    LoginRequestDto dto = new LoginRequestDto("john", "wrong-password");

    CredentialEntity credentialEntity = new CredentialEntity();
    credentialEntity.setUserId(1L);
    credentialEntity.setUsername("john");
    credentialEntity.setPasswordHash("hashed-password");
    credentialEntity.setRole(Role.USER);

    when(credentialRepository.findByUsername("john")).thenReturn(Optional.of(credentialEntity));
    when(passwordEncoder.matches("wrong-password", "hashed-password")).thenReturn(false);

    assertThrows(InvalidCredentialsException.class, () -> authService.login(dto));

    verifyNoInteractions(jwtService);
  }

  @Test
  void register_shouldThrowUsernameTaken_whenUsernameAlreadyExists() {
    RegisterRequestDto dto =
        new RegisterRequestDto(
            "john", "password123", "John", "Doe", LocalDate.of(1990, 1, 1), "john@example.com");

    when(credentialRepository.existsByUsername("john")).thenReturn(true);

    assertThrows(UsernameTakenException.class, () -> authService.register(dto));

    verifyNoInteractions(userServiceClient, credentialMapper, passwordEncoder);
  }

  @Test
  void register_shouldSaveCredential_whenUsernameIsFree() {
    RegisterRequestDto dto =
        new RegisterRequestDto(
            "john", "password123", "John", "Doe", LocalDate.of(1990, 1, 1), "john@example.com");

    UserServiceResponseDto userServiceResponse = new UserServiceResponseDto(42L);
    CredentialEntity mappedEntity = new CredentialEntity();

    when(credentialRepository.existsByUsername("john")).thenReturn(false);
    when(userServiceClient.createUser(any(UserServiceCreateRequestDto.class)))
        .thenReturn(userServiceResponse);
    when(credentialMapper.toEntity(dto)).thenReturn(mappedEntity);
    when(passwordEncoder.encode("password123")).thenReturn("hashed-password");

    authService.register(dto);

    InOrder inOrder = inOrder(credentialRepository, userServiceClient, credentialMapper);
    inOrder.verify(credentialRepository).existsByUsername("john");
    inOrder.verify(userServiceClient).createUser(any(UserServiceCreateRequestDto.class));
    inOrder.verify(credentialMapper).toEntity(dto);
    inOrder.verify(credentialRepository).saveAndFlush(mappedEntity);

    assertEquals(42L, mappedEntity.getUserId());
    assertEquals("hashed-password", mappedEntity.getPasswordHash());
    assertEquals(Role.USER, mappedEntity.getRole());
    verify(userServiceClient, never()).deleteUser(any());
  }

  @Test
  void register_shouldDeleteRemoteUserAndRethrow_whenLocalSaveFails() {
    RegisterRequestDto dto =
        new RegisterRequestDto(
            "john", "password123", "John", "Doe", LocalDate.of(1990, 1, 1), "john@example.com");

    UserServiceResponseDto userServiceResponse = new UserServiceResponseDto(42L);
    CredentialEntity mappedEntity = new CredentialEntity();
    DataIntegrityViolationException saveFailure = new DataIntegrityViolationException("duplicate");

    when(credentialRepository.existsByUsername("john")).thenReturn(false);
    when(userServiceClient.createUser(any(UserServiceCreateRequestDto.class)))
        .thenReturn(userServiceResponse);
    when(credentialMapper.toEntity(dto)).thenReturn(mappedEntity);
    when(passwordEncoder.encode("password123")).thenReturn("hashed-password");
    when(credentialRepository.saveAndFlush(mappedEntity)).thenThrow(saveFailure);

    DataIntegrityViolationException thrown =
        assertThrows(DataIntegrityViolationException.class, () -> authService.register(dto));

    assertSame(saveFailure, thrown);

    InOrder inOrder = inOrder(userServiceClient, credentialRepository);
    inOrder.verify(userServiceClient).createUser(any(UserServiceCreateRequestDto.class));
    inOrder.verify(credentialRepository).saveAndFlush(mappedEntity);
    inOrder.verify(userServiceClient).deleteUser(42L);
  }

  @Test
  void refresh_shouldReturnNewAccessToken_whenRefreshTokenIsValid() {
    String refreshToken = "refresh-token";

    Claims claims = mock(Claims.class);
    when(claims.getSubject()).thenReturn("1");
    when(jwtService.parseClaims(refreshToken)).thenReturn(claims);

    CredentialEntity credentialEntity = new CredentialEntity();
    credentialEntity.setUserId(1L);
    credentialEntity.setRole(Role.ADMIN);

    when(credentialRepository.findByUserId(1L)).thenReturn(Optional.of(credentialEntity));
    when(jwtService.generateAccessToken(1L, "ADMIN")).thenReturn("new-access-token");

    TokenResponseDto result = authService.refresh(refreshToken);

    assertEquals("new-access-token", result.accessToken());
    assertEquals(refreshToken, result.refreshToken());
    verify(jwtService).generateAccessToken(1L, "ADMIN");
  }

  @Test
  void refresh_shouldThrowInvalidCredentials_whenUserNoLongerExists() {
    String refreshToken = "refresh-token";

    Claims claims = mock(Claims.class);
    when(claims.getSubject()).thenReturn("1");
    when(jwtService.parseClaims(refreshToken)).thenReturn(claims);
    when(credentialRepository.findByUserId(1L)).thenReturn(Optional.empty());

    assertThrows(InvalidCredentialsException.class, () -> authService.refresh(refreshToken));

    verify(jwtService, never()).generateAccessToken(any(), any());
  }

  @Test
  void refresh_shouldPropagateJwtException_whenTokenIsInvalidOrExpired() {
    String refreshToken = "garbage-token";

    when(jwtService.parseClaims(refreshToken)).thenThrow(new JwtException("invalid token"));

    assertThrows(JwtException.class, () -> authService.refresh(refreshToken));

    verifyNoInteractions(credentialRepository);
  }
}
