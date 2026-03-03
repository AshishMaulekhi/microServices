package com.microservice.orderservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class OrderResponse {
   private Long id;
   private Long productId;
   private String userEmail;
   private Integer quantity;
   private BigDecimal totalPrice;
   private String status;
   private LocalDateTime createdAt;
   private LocalDateTime updatedAt;
}
