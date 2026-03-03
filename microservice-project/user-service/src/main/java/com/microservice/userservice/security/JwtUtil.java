package com.microservice.userservice.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Component
public class JwtUtil {

   @Value("${app.jwt.secret}")
   private String jwtSecret;

   @Value("${app.jwt.expiration-ms}")
   private long jwtExpirationMs;

   private SecretKey getSigningKey() {
      return Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
   }

   public String generateToken(Long userId, String email, String role) {
      Map<String, Object> claims = new HashMap<>();
      claims.put("userId", userId.toString());
      claims.put("role", role);

      return Jwts.builder()
            .claims(claims)
            .subject(email)
            .issuedAt(new Date())
            .expiration(new Date(System.currentTimeMillis() + jwtExpirationMs))
            .signWith(getSigningKey())
            .compact();
   }

   public Claims extractAllClaims(String token) {
      return Jwts.parser()
            .verifyWith(getSigningKey())
            .build()
            .parseSignedClaims(token)
            .getPayload();
   }

   public boolean isTokenValid(String token) {
      try {
         extractAllClaims(token);
         return true;
      } catch (JwtException | IllegalArgumentException e) {
         return false;
      }
   }
}
