package com.innowise.academy.auth_service.exception;

public class KeyGenerationException extends RuntimeException {

    public KeyGenerationException(Throwable cause) {
        super(ErrorCode.KEY_GENERATION_FAILED.format(), cause);
    }
}
