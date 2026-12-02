package com.innowise.academy.auth_service.controller;

import com.innowise.academy.auth_service.dto.response.JwkDto;
import com.innowise.academy.auth_service.dto.response.JwksResponseDto;
import java.security.KeyPair;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class JwksController {

  private final KeyPair keyPair;

  @GetMapping("/.well-known/jwks.json")
  public JwksResponseDto getJwks() {
    RSAPublicKey publicKey = (RSAPublicKey) keyPair.getPublic();

    String modulus =
        Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(publicKey.getModulus().toByteArray());
    String exponent =
        Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(publicKey.getPublicExponent().toByteArray());

    JwkDto jwk = new JwkDto("RSA", modulus, exponent, "RS256", "sig");
    return new JwksResponseDto(List.of(jwk));
  }
}
