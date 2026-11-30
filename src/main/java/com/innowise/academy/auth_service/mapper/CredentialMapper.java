package com.innowise.academy.auth_service.mapper;

import com.innowise.academy.auth_service.dto.request.RegisterRequestDto;
import com.innowise.academy.auth_service.entity.CredentialEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CredentialMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "userId", ignore = true)
    @Mapping(target = "passwordHash", ignore = true)
    @Mapping(target = "role", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    CredentialEntity toEntity(RegisterRequestDto dto);
}