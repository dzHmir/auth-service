package com.innowise.academy.auth_service.dto.response;

public record JwkDto(
        String kty,
        String n,
        String e,
        String alg,
        String use
) {
}
