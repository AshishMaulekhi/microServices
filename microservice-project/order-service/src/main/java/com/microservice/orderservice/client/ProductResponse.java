package com.microservice.orderservice.client;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO matching ProductResponse from product-service.
 * Used by the Feign client to deserialize the response.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ProductResponse {
   private Long id;
   private String name;
   private String description;
   private BigDecimal price;
   private Integer quantity;
   private LocalDateTime createdAt;
   private LocalDateTime updatedAt;
}
