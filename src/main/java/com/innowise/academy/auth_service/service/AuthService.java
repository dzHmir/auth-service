package com.innowise.academy.auth_service.service;

import com.innowise.academy.auth_service.dto.request.LoginRequestDto;
import com.innowise.academy.auth_service.dto.request.RegisterRequestDto;
import com.innowise.academy.auth_service.dto.response.TokenResponseDto;

public interface AuthService {
    void register(RegisterRequestDto dto);
    TokenResponseDto login(LoginRequestDto dto);
    TokenResponseDto refresh(String refreshToken);
}
