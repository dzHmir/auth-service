package com.innowise.academy.auth_service.dto.request;

import java.time.LocalDate;

public record UserServiceCreateRequestDto(
        String name,
        String surname,
        LocalDate birthDate,
        String email
) {
}