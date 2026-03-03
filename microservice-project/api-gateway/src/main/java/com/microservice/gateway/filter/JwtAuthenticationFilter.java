package com.microservice.gateway.filter;

import com.microservice.gateway.security.JwtUtil;
import io.jsonwebtoken.Claims;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Global JWT Authentication Filter.
 * Runs on every request. Skips open endpoints (e.g. /auth/**).
 * For all other routes, validates Bearer token and adds user metadata headers.
 */
@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

   private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

   private static final List<String> OPEN_PATHS = List.of("/auth/register", "/auth/login");

   @Autowired
   private JwtUtil jwtUtil;

   @Override
   public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
      String path = exchange.getRequest().getPath().value();

      if (isOpenPath(path)) {
         log.debug("[Auth Filter] Skipping auth for open path: {}", path);
         return chain.filter(exchange);
      }

      String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

      if (authHeader == null || !authHeader.startsWith("Bearer ")) {
         log.warn("[Auth Filter] Missing or invalid Authorization header for path: {}", path);
         return onError(exchange, HttpStatus.UNAUTHORIZED);
      }

      String token = authHeader.substring(7);

      if (!jwtUtil.isTokenValid(token)) {
         log.warn("[Auth Filter] Invalid JWT token for path: {}", path);
         return onError(exchange, HttpStatus.UNAUTHORIZED);
      }

      Claims claims = jwtUtil.extractAllClaims(token);
      String userId = claims.get("userId", String.class);
      String email = claims.getSubject();
      String role = claims.get("role", String.class);

      log.debug("[Auth Filter] Authenticated user: {} role: {} path: {}", email, role, path);

      // Propagate user info to downstream services via headers
      ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
            .header("X-User-Id", userId != null ? userId : "")
            .header("X-User-Email", email != null ? email : "")
            .header("X-User-Role", role != null ? role : "")
            .build();

      return chain.filter(exchange.mutate().request(mutatedRequest).build());
   }

   private boolean isOpenPath(String path) {
      return OPEN_PATHS.stream().anyMatch(path::startsWith);
   }

   private Mono<Void> onError(ServerWebExchange exchange, HttpStatus status) {
      ServerHttpResponse response = exchange.getResponse();
      response.setStatusCode(status);
      return response.setComplete();
   }

   @Override
   public int getOrder() {
      return -1; // After logging filter, before routing
   }
}
