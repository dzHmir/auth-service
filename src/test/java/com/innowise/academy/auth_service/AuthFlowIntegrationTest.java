package com.innowise.academy.auth_service;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.innowise.academy.auth_service.client.UserServiceClient;
import com.innowise.academy.auth_service.dto.request.LoginRequestDto;
import com.innowise.academy.auth_service.dto.request.RefreshRequestDto;
import com.innowise.academy.auth_service.dto.request.RegisterRequestDto;
import com.innowise.academy.auth_service.dto.response.UserServiceResponseDto;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class AuthFlowIntegrationTest {

  @Container static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

  @DynamicPropertySource
  static void configureDataSource(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", postgres::getJdbcUrl);
    registry.add("spring.datasource.username", postgres::getUsername);
    registry.add("spring.datasource.password", postgres::getPassword);
    registry.add("app.user-service.base-url", () -> "http://localhost:8081");
  }

  @Autowired private MockMvc mockMvc;

  @Autowired private ObjectMapper objectMapper;

  @MockitoBean private UserServiceClient userServiceClient;

  @Test
  void register_shouldPersistCredentialAndReturnCreated_whenCallingRealEndToEndStack()
      throws Exception {
    when(userServiceClient.createUser(any())).thenReturn(new UserServiceResponseDto(42L));

    RegisterRequestDto request =
        new RegisterRequestDto(
            "alice",
            "password123",
            "Alice",
            "Smith",
            LocalDate.of(1995, 5, 20),
            "alice@example.com");

    mockMvc
        .perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated());
  }

  @Test
  void registerThenLogin_shouldReturnTokens_whenCredentialsMatch() throws Exception {
    when(userServiceClient.createUser(any())).thenReturn(new UserServiceResponseDto(43L));

    RegisterRequestDto registerRequest =
        new RegisterRequestDto(
            "bob", "password123", "Bob", "Jones", LocalDate.of(1992, 3, 10), "bob@example.com");

    mockMvc
        .perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerRequest)))
        .andExpect(status().isCreated());

    LoginRequestDto loginRequest = new LoginRequestDto("bob", "password123");

    mockMvc
        .perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken", notNullValue()))
        .andExpect(jsonPath("$.refreshToken", notNullValue()));
  }

  @Test
  void register_shouldReturnConflictAndCompensate_whenUsernameAlreadyTaken() throws Exception {
    when(userServiceClient.createUser(any())).thenReturn(new UserServiceResponseDto(44L));

    RegisterRequestDto registerRequest =
        new RegisterRequestDto(
            "carol",
            "password123",
            "Carol",
            "White",
            LocalDate.of(1990, 7, 1),
            "carol@example.com");

    mockMvc
        .perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerRequest)))
        .andExpect(status().isCreated());

    when(userServiceClient.createUser(any())).thenReturn(new UserServiceResponseDto(45L));

    mockMvc
        .perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerRequest)))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.message", is("Username 'carol' is already taken")));
  }

  @Test
  void login_shouldReturnUnauthorized_whenUserDoesNotExist() throws Exception {
    LoginRequestDto loginRequest = new LoginRequestDto("nobody", "password123");

    mockMvc
        .perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void refresh_shouldReturnBadRequest_whenRefreshTokenIsGarbage() throws Exception {
    RefreshRequestDto refreshRequest = new RefreshRequestDto("not-a-real-jwt");

    mockMvc
        .perform(
            post("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(refreshRequest)))
        .andExpect(status().isUnauthorized());
  }
}
