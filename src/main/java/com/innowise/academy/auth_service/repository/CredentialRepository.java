package com.innowise.academy.auth_service.repository;

import com.innowise.academy.auth_service.entity.CredentialEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CredentialRepository extends JpaRepository<CredentialEntity, Long> {

    Optional<CredentialEntity> findByUsername(String username);

    boolean existsByUsername(String username);

    Optional<CredentialEntity> findByUserId(Long userId);
}
