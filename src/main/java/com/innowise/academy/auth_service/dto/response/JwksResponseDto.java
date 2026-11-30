package com.innowise.academy.auth_service.dto.response;

import java.util.List;

public record JwksResponseDto(
        List<JwkDto> keys
) {
}