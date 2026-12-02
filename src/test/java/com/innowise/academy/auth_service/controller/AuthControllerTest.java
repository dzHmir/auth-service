package com.innowise.academy.auth_service.controller;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.innowise.academy.auth_service.config.SecurityConfig;
import com.innowise.academy.auth_service.dto.request.LoginRequestDto;
import com.innowise.academy.auth_service.dto.request.RefreshRequestDto;
import com.innowise.academy.auth_service.dto.request.RegisterRequestDto;
import com.innowise.academy.auth_service.dto.response.TokenResponseDto;
import com.innowise.academy.auth_service.exception.GlobalExceptionHandler;
import com.innowise.academy.auth_service.exception.InvalidCredentialsException;
import com.innowise.academy.auth_service.exception.UsernameTakenException;
import com.innowise.academy.auth_service.service.AuthService;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = "app.user-service.base-url=http://localhost:8081")
class AuthControllerTest {

  @Autowired private MockMvc mockMvc;

  @Autowired private ObjectMapper objectMapper;

  @MockitoBean private AuthService authService;

  private RegisterRequestDto validRegisterRequest() {
    return new RegisterRequestDto(
        "john", "password123", "John", "Doe", LocalDate.of(1990, 1, 1), "john@example.com");
  }

  @Test
  void register_shouldReturnCreated_whenRequestIsValid() throws Exception {
    mockMvc
        .perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validRegisterRequest())))
        .andExpect(status().isCreated());

    verify(authService).register(any(RegisterRequestDto.class));
  }

  @Test
  void register_shouldReturnConflict_whenUsernameIsTaken() throws Exception {
    doThrow(new UsernameTakenException("john"))
        .when(authService)
        .register(any(RegisterRequestDto.class));

    mockMvc
        .perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validRegisterRequest())))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.message", is("Username 'john' is already taken")));
  }

  @Test
  void register_shouldReturnBadRequest_whenEmailIsInvalid() throws Exception {
    RegisterRequestDto invalidRequest =
        new RegisterRequestDto(
            "john", "password123", "John", "Doe", LocalDate.of(1990, 1, 1), "not-an-email");

    mockMvc
        .perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(authService);
  }

  @Test
  void login_shouldReturnTokens_whenCredentialsAreValid() throws Exception {
    LoginRequestDto request = new LoginRequestDto("john", "password123");
    TokenResponseDto tokens = new TokenResponseDto("access-token", "refresh-token");

    when(authService.login(request)).thenReturn(tokens);

    mockMvc
        .perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken", is("access-token")))
        .andExpect(jsonPath("$.refreshToken", is("refresh-token")));
  }

  @Test
  void login_shouldReturnUnauthorized_whenCredentialsAreInvalid() throws Exception {
    LoginRequestDto request = new LoginRequestDto("john", "wrong-password");

    when(authService.login(request)).thenThrow(new InvalidCredentialsException());

    mockMvc
        .perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.message", is("Invalid username or password")));
  }

  @Test
  void login_shouldReturnBadRequest_whenUsernameIsBlank() throws Exception {
    LoginRequestDto request = new LoginRequestDto("", "password123");

    mockMvc
        .perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(authService);
  }

  @Test
  void refresh_shouldReturnNewTokens_whenRefreshTokenIsValid() throws Exception {
    RefreshRequestDto request = new RefreshRequestDto("valid-refresh-token");
    TokenResponseDto tokens = new TokenResponseDto("new-access-token", "new-refresh-token");

    when(authService.refresh("valid-refresh-token")).thenReturn(tokens);

    mockMvc
        .perform(
            post("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken", is("new-access-token")))
        .andExpect(jsonPath("$.refreshToken", is("new-refresh-token")));
  }

  @Test
  void refresh_shouldReturnBadRequest_whenRefreshTokenIsBlank() throws Exception {
    RefreshRequestDto request = new RefreshRequestDto("");

    mockMvc
        .perform(
            post("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(authService);
  }
}
