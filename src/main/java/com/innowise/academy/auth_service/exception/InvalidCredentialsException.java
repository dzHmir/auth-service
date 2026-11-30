package com.innowise.academy.auth_service.exception;

public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super(ErrorCode.INVALID_CREDENTIALS.format());
    }
}
