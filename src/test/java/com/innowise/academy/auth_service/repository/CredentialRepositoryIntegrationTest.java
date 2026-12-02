package com.innowise.academy.auth_service.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace.NONE;

import com.innowise.academy.auth_service.config.JpaConfig;
import com.innowise.academy.auth_service.entity.CredentialEntity;
import com.innowise.academy.auth_service.entity.Role;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@DataJpaTest
@AutoConfigureTestDatabase(replace = NONE)
@Testcontainers
@Import(JpaConfig.class)
@TestPropertySource(properties = "app.user-service.base-url=http://localhost:8081")
class CredentialRepositoryIntegrationTest {

  @Container static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

  @DynamicPropertySource
  static void configureDataSource(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", postgres::getJdbcUrl);
    registry.add("spring.datasource.username", postgres::getUsername);
    registry.add("spring.datasource.password", postgres::getPassword);
  }

  @Autowired private CredentialRepository credentialRepository;

  private CredentialEntity newCredential(String username) {
    CredentialEntity entity = new CredentialEntity();
    entity.setUserId(1L);
    entity.setUsername(username);
    entity.setPasswordHash("hashed-password");
    entity.setRole(Role.USER);
    return entity;
  }

  @Test
  void save_shouldPersistAndAutoGenerateId_andSetCreatedAt() {
    CredentialEntity entity = newCredential("john");

    CredentialEntity saved = credentialRepository.save(entity);

    assertNotNull(saved.getId());
    assertNotNull(saved.getCreatedAt());
  }

  @Test
  void findByUsername_shouldReturnEntity_whenUsernameExists() {
    credentialRepository.save(newCredential("john"));

    Optional<CredentialEntity> found = credentialRepository.findByUsername("john");

    assertTrue(found.isPresent());
    assertEquals("john", found.get().getUsername());
    assertEquals(Role.USER, found.get().getRole());
  }

  @Test
  void findByUsername_shouldReturnEmpty_whenUsernameDoesNotExist() {
    Optional<CredentialEntity> found = credentialRepository.findByUsername("missing");

    assertTrue(found.isEmpty());
  }

  @Test
  void existsByUsername_shouldReturnTrue_whenUsernameExists() {
    credentialRepository.save(newCredential("john"));

    assertTrue(credentialRepository.existsByUsername("john"));
  }

  @Test
  void existsByUsername_shouldReturnFalse_whenUsernameDoesNotExist() {
    assertFalse(credentialRepository.existsByUsername("missing"));
  }

  @Test
  void findByUserId_shouldReturnEntity_whenUserIdExists() {
    CredentialEntity saved = credentialRepository.save(newCredential("john"));

    Optional<CredentialEntity> found = credentialRepository.findByUserId(saved.getUserId());

    assertTrue(found.isPresent());
    assertEquals("john", found.get().getUsername());
  }

  @Test
  void save_shouldThrowDataIntegrityViolation_whenUsernameIsDuplicate() {
    credentialRepository.saveAndFlush(newCredential("john"));

    assertThrows(
        DataIntegrityViolationException.class,
        () -> credentialRepository.saveAndFlush(newCredential("john")));
  }
}
