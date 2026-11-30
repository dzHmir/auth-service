package com.innowise.academy.auth_service.dto.request;

import jakarta.validation.constraints.NotBlank;

public record RefreshRequestDto(

        @NotBlank
        String refreshToken
) {
}
