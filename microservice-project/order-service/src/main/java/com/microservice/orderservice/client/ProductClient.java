package com.microservice.orderservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Feign client for product-service.
 * Uses Eureka (lb://product-service) for load-balanced service discovery.
 */
@FeignClient(name = "product-service")
public interface ProductClient {

   @GetMapping("/api/products/{id}")
   ProductResponse getProductById(@PathVariable("id") Long id);
}
