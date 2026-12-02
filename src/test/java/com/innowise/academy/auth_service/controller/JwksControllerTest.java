package com.innowise.academy.auth_service.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.innowise.academy.auth_service.dto.response.JwkDto;
import com.innowise.academy.auth_service.dto.response.JwksResponseDto;
import java.math.BigInteger;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JwksControllerTest {

  private KeyPair keyPair;
  private JwksController jwksController;

  @BeforeEach
  void setUp() throws NoSuchAlgorithmException {
    KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
    generator.initialize(2048);
    keyPair = generator.generateKeyPair();
    jwksController = new JwksController(keyPair);
  }

  @Test
  void getJwks_shouldReturnSingleRsaSigningKey_withExpectedMetadata() {
    JwksResponseDto response = jwksController.getJwks();

    assertEquals(1, response.keys().size());

    JwkDto jwk = response.keys().get(0);
    assertEquals("RSA", jwk.kty());
    assertEquals("RS256", jwk.alg());
    assertEquals("sig", jwk.use());
    assertNotNull(jwk.n());
    assertNotNull(jwk.e());
  }

  @Test
  void getJwks_shouldEncodeModulusAndExponent_withoutBase64Padding() {
    JwkDto jwk = jwksController.getJwks().keys().get(0);

    assertEquals(-1, jwk.n().indexOf('='));
    assertEquals(-1, jwk.e().indexOf('='));
  }

  @Test
  void getJwks_shouldEncodeTheSamePublicKey_thatSignsTokens()
      throws NoSuchAlgorithmException, InvalidKeySpecException {
    RSAPublicKey originalPublicKey = (RSAPublicKey) keyPair.getPublic();
    JwkDto jwk = jwksController.getJwks().keys().get(0);

    BigInteger decodedModulus = new BigInteger(1, Base64.getUrlDecoder().decode(jwk.n()));
    BigInteger decodedExponent = new BigInteger(1, Base64.getUrlDecoder().decode(jwk.e()));

    RSAPublicKeySpec reconstructedSpec = new RSAPublicKeySpec(decodedModulus, decodedExponent);
    RSAPublicKey reconstructedPublicKey =
        (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(reconstructedSpec);

    assertEquals(originalPublicKey.getModulus(), reconstructedPublicKey.getModulus());
    assertEquals(originalPublicKey.getPublicExponent(), reconstructedPublicKey.getPublicExponent());
  }
}
