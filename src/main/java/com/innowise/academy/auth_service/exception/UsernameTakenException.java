package com.innowise.academy.auth_service.exception;

public class UsernameTakenException extends RuntimeException {
    public UsernameTakenException(String username) {
        super(ErrorCode.USERNAME_TAKEN.format(username));
    }
}
