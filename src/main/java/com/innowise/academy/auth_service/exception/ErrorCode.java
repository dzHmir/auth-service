package com.innowise.academy.auth_service.exception;

public enum ErrorCode {
  KEY_GENERATION_FAILED("Failed to generate RSA key pair for JWT signing"),
  USERNAME_TAKEN("Username '%s' is already taken"),
  INVALID_CREDENTIALS("Invalid username or password"),
  USER_SERVICE_UNAVAILABLE("User service is currently unavailable, please try again later");

  private final String template;

  ErrorCode(String template) {
    this.template = template;
  }

  public String format(Object... args) {
    return String.format(template, args);
  }
}
