package com.innowise.academy.auth_service.client;

import com.innowise.academy.auth_service.dto.request.UserServiceCreateRequestDto;
import com.innowise.academy.auth_service.dto.response.UserServiceResponseDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "user-service", url = "${app.user-service.base-url}")
public interface UserServiceClient {

  @PostMapping("/api/users")
  UserServiceResponseDto createUser(@RequestBody UserServiceCreateRequestDto requestDto);

  @DeleteMapping("/api/users/{id}")
  void deleteUser(@PathVariable("id") Long userId);
}
