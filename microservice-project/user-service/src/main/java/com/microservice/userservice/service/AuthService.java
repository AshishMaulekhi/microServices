package com.microservice.userservice.service;

import com.microservice.userservice.dto.AuthResponse;
import com.microservice.userservice.dto.LoginRequest;
import com.microservice.userservice.dto.RegisterRequest;
import com.microservice.userservice.entity.Role;
import com.microservice.userservice.entity.User;
import com.microservice.userservice.repository.UserRepository;
import com.microservice.userservice.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

   private final UserRepository userRepository;
   private final JwtUtil jwtUtil;
   private final PasswordEncoder passwordEncoder;

   public AuthResponse register(RegisterRequest request) {
      if (userRepository.existsByEmail(request.getEmail())) {
         throw new RuntimeException("Email already registered: " + request.getEmail());
      }

      Role role = (request.getRole() != null && !request.getRole().isBlank())
            ? Role.valueOf(request.getRole().toUpperCase())
            : Role.USER;

      User user = User.builder()
            .name(request.getName())
            .email(request.getEmail())
            .password(passwordEncoder.encode(request.getPassword()))
            .role(role)
            .build();

      User savedUser = userRepository.save(user);
      log.info("Registered new user: {} with role: {}", savedUser.getEmail(), savedUser.getRole());

      String token = jwtUtil.generateToken(savedUser.getId(), savedUser.getEmail(), savedUser.getRole().name());

      return AuthResponse.builder()
            .token(token)
            .email(savedUser.getEmail())
            .name(savedUser.getName())
            .role(savedUser.getRole().name())
            .build();
   }

   public AuthResponse login(LoginRequest request) {
      User user = userRepository.findByEmail(request.getEmail())
            .orElseThrow(() -> new RuntimeException("User not found with email: " + request.getEmail()));

      if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
         throw new RuntimeException("Invalid credentials");
      }

      log.info("User logged in: {}", user.getEmail());
      String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole().name());

      return AuthResponse.builder()
            .token(token)
            .email(user.getEmail())
            .name(user.getName())
            .role(user.getRole().name())
            .build();
   }
}
