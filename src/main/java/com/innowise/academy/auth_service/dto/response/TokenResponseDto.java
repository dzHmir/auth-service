package com.innowise.academy.auth_service.dto.response;

public record TokenResponseDto(
        String accessToken,
        String refreshToken
) {
}
