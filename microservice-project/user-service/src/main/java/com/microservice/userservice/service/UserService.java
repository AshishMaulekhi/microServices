package com.microservice.userservice.service;

import com.microservice.userservice.dto.UserResponse;
import com.microservice.userservice.entity.User;
import com.microservice.userservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

   private final UserRepository userRepository;

   public List<UserResponse> getAllUsers() {
      return userRepository.findAll().stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
   }

   public UserResponse getUserById(Long id) {
      User user = userRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("User not found with id: " + id));
      return toResponse(user);
   }

   private UserResponse toResponse(User user) {
      return UserResponse.builder()
            .id(user.getId())
            .name(user.getName())
            .email(user.getEmail())
            .role(user.getRole().name())
            .createdAt(user.getCreatedAt())
            .build();
   }
}
