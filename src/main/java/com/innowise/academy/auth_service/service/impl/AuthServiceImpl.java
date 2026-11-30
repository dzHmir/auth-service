package com.innowise.academy.auth_service.service.impl;

import com.innowise.academy.auth_service.client.UserServiceClient;
import com.innowise.academy.auth_service.dto.request.LoginRequestDto;
import com.innowise.academy.auth_service.dto.request.RegisterRequestDto;
import com.innowise.academy.auth_service.dto.request.UserServiceCreateRequestDto;
import com.innowise.academy.auth_service.dto.response.TokenResponseDto;
import com.innowise.academy.auth_service.dto.response.UserServiceResponseDto;
import com.innowise.academy.auth_service.entity.CredentialEntity;
import com.innowise.academy.auth_service.entity.Role;
import com.innowise.academy.auth_service.exception.InvalidCredentialsException;
import com.innowise.academy.auth_service.exception.UsernameTakenException;
import com.innowise.academy.auth_service.mapper.CredentialMapper;
import com.innowise.academy.auth_service.repository.CredentialRepository;
import com.innowise.academy.auth_service.service.AuthService;
import com.innowise.academy.auth_service.service.JwtService;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final CredentialRepository credentialRepository;
    private final CredentialMapper credentialMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserServiceClient userServiceClient;

    @Override
    @Transactional
    public void register(RegisterRequestDto dto) {
        if (credentialRepository.existsByUsername(dto.username())) {
            throw new UsernameTakenException(dto.username());
        }

        UserServiceResponseDto userServiceResponse = userServiceClient.createUser(
                new UserServiceCreateRequestDto(
                        dto.name(),
                        dto.surname(),
                        dto.birthDate(),
                        dto.email())
        );

        CredentialEntity credentialEntity = credentialMapper.toEntity(dto);
        credentialEntity.setPasswordHash(passwordEncoder.encode(dto.password()));
        credentialEntity.setRole(Role.USER);
        credentialEntity.setUserId(userServiceResponse.id());

        try {
            credentialRepository.save(credentialEntity);
        } catch (DataIntegrityViolationException e) {
            userServiceClient.deleteUser(userServiceResponse.id());
            throw e;
        }

    }

    @Override
    public TokenResponseDto login(LoginRequestDto dto) {
        CredentialEntity credentialEntity = credentialRepository.findByUsername(dto.username())
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(dto.password(), credentialEntity.getPasswordHash())){
            throw new InvalidCredentialsException();
        }

        String accessToken = jwtService.generateAccessToken(
                credentialEntity.getUserId(),
                credentialEntity.getRole().name());

        String refreshToken = jwtService.generateRefreshToken(credentialEntity.getUserId());

        return new TokenResponseDto(accessToken,refreshToken);
    }

    @Override
    public TokenResponseDto refresh(String refreshToken) {
        Claims claims = jwtService.parseClaims(refreshToken);
        Long userId = Long.valueOf(claims.getSubject());

        CredentialEntity credentialEntity = credentialRepository.findByUserId(userId)
                .orElseThrow(InvalidCredentialsException::new);

        String accessToken = jwtService.generateAccessToken(
                credentialEntity.getUserId(),
                credentialEntity.getRole().name());

        return new TokenResponseDto(accessToken, refreshToken);
    }
}
