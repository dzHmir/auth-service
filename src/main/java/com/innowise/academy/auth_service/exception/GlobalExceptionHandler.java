package com.innowise.academy.auth_service.exception;

import com.innowise.academy.auth_service.dto.response.ErrorResponseDto;
import feign.FeignException;
import io.jsonwebtoken.JwtException;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(UsernameTakenException.class)
  public ResponseEntity<ErrorResponseDto> handleUsernameTaken(UsernameTakenException e) {
    return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponseDto(e.getMessage()));
  }

  @ExceptionHandler(InvalidCredentialsException.class)
  public ResponseEntity<ErrorResponseDto> handleInvalidCredentials(InvalidCredentialsException e) {
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
        .body(new ErrorResponseDto(e.getMessage()));
  }

  @ExceptionHandler(JwtException.class)
  public ResponseEntity<ErrorResponseDto> handleJwtException(JwtException e) {
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
        .body(new ErrorResponseDto("Invalid or expired token"));
  }

  @ExceptionHandler(KeyGenerationException.class)
  public ResponseEntity<ErrorResponseDto> handleKeyGeneration(KeyGenerationException e) {
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(new ErrorResponseDto(e.getMessage()));
  }

  @ExceptionHandler(FeignException.class)
  public ResponseEntity<ErrorResponseDto> handleFeignException(FeignException e) {
    return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
        .body(new ErrorResponseDto(ErrorCode.USER_SERVICE_UNAVAILABLE.format()));
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponseDto> handleValidation(MethodArgumentNotValidException e) {
    String message =
        e.getBindingResult().getFieldErrors().stream()
            .map(error -> error.getField() + ": " + error.getDefaultMessage())
            .collect(Collectors.joining(", "));

    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponseDto(message));
  }
}
