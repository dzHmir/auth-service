package com.innowise.academy.auth_service.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.innowise.academy.auth_service.dto.response.ErrorResponseDto;
import feign.FeignException;
import io.jsonwebtoken.ExpiredJwtException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

class GlobalExceptionHandlerTest {

  private GlobalExceptionHandler globalExceptionHandler;

  @BeforeEach
  void setUp() {
    globalExceptionHandler = new GlobalExceptionHandler();
  }

  @Test
  void handleUsernameTaken_shouldReturnConflict_withExceptionMessage() {
    UsernameTakenException exception = new UsernameTakenException("john");

    ResponseEntity<ErrorResponseDto> response =
        globalExceptionHandler.handleUsernameTaken(exception);

    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    assertEquals("Username 'john' is already taken", response.getBody().message());
  }

  @Test
  void handleInvalidCredentials_shouldReturnUnauthorized_withExceptionMessage() {
    InvalidCredentialsException exception = new InvalidCredentialsException();

    ResponseEntity<ErrorResponseDto> response =
        globalExceptionHandler.handleInvalidCredentials(exception);

    assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    assertEquals("Invalid username or password", response.getBody().message());
  }

  @Test
  void handleJwtException_shouldReturnUnauthorized_withGenericMessage() {
    ExpiredJwtException exception = new ExpiredJwtException(null, null, "token expired");

    ResponseEntity<ErrorResponseDto> response =
        globalExceptionHandler.handleJwtException(exception);

    assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    assertEquals("Invalid or expired token", response.getBody().message());
  }

  @Test
  void handleKeyGeneration_shouldReturnInternalServerError_withExceptionMessage() {
    KeyGenerationException exception = new KeyGenerationException(new RuntimeException("boom"));

    ResponseEntity<ErrorResponseDto> response =
        globalExceptionHandler.handleKeyGeneration(exception);

    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
    assertEquals("Failed to generate RSA key pair for JWT signing", response.getBody().message());
  }

  @Test
  void handleFeignException_shouldReturnBadGateway_withGenericMessage() {
    FeignException exception = mock(FeignException.class);

    ResponseEntity<ErrorResponseDto> response = globalExceptionHandler.handleFeignException(exception);

    assertEquals(HttpStatus.BAD_GATEWAY, response.getStatusCode());
    assertEquals(
        "User service is currently unavailable, please try again later",
        response.getBody().message());
  }

  @Test
  void handleValidation_shouldReturnBadRequest_withFieldErrorsJoined() {
    MethodArgumentNotValidException exception = mock(MethodArgumentNotValidException.class);
    BindingResult bindingResult = mock(BindingResult.class);
    FieldError fieldError = new FieldError("registerRequestDto", "username", "must not be blank");

    when(exception.getBindingResult()).thenReturn(bindingResult);
    when(bindingResult.getFieldErrors()).thenReturn(List.of(fieldError));

    ResponseEntity<ErrorResponseDto> response = globalExceptionHandler.handleValidation(exception);

    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertEquals("username: must not be blank", response.getBody().message());
  }
}
