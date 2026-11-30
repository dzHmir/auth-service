package com.innowise.academy.auth_service.client;

import com.innowise.academy.auth_service.dto.request.UserServiceCreateRequestDto;
import com.innowise.academy.auth_service.dto.response.UserServiceResponseDto;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class UserServiceClient {

    private final WebClient webClient;

    public UserServiceClient(WebClient userServiceWebClient) {
        this.webClient = userServiceWebClient;
    }

    public UserServiceResponseDto createUser(UserServiceCreateRequestDto requestDto) {
        return webClient.post()
                .uri("/api/users")
                .bodyValue(requestDto)
                .retrieve()
                .bodyToMono(UserServiceResponseDto.class)
                .block();
    }

    public void deleteUser(Long userId) {
        webClient.delete()
                .uri("/api/users/{id}", userId)
                .retrieve()
                .toBodilessEntity()
                .block();
    }
}
