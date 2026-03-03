package com.microservice.orderservice.controller;

import com.microservice.orderservice.dto.OrderRequest;
import com.microservice.orderservice.dto.OrderResponse;
import com.microservice.orderservice.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

   private final OrderService orderService;

   @PostMapping
   public ResponseEntity<OrderResponse> create(@Valid @RequestBody OrderRequest request,
         HttpServletRequest httpRequest) {
      // X-User-Email header is injected by the API Gateway JWT filter
      String userEmail = httpRequest.getHeader("X-User-Email");
      return ResponseEntity.status(HttpStatus.CREATED).body(orderService.createOrder(request, userEmail));
   }

   @GetMapping
   public ResponseEntity<List<OrderResponse>> getAll() {
      return ResponseEntity.ok(orderService.getAllOrders());
   }

   @GetMapping("/{id}")
   public ResponseEntity<OrderResponse> getById(@PathVariable Long id) {
      return ResponseEntity.ok(orderService.getOrderById(id));
   }

   @PutMapping("/{id}")
   public ResponseEntity<OrderResponse> update(@PathVariable Long id,
         @Valid @RequestBody OrderRequest request) {
      return ResponseEntity.ok(orderService.updateOrder(id, request));
   }

   @DeleteMapping("/{id}")
   public ResponseEntity<Void> delete(@PathVariable Long id) {
      orderService.deleteOrder(id);
      return ResponseEntity.noContent().build();
   }

   @GetMapping("/my-orders")
   public ResponseEntity<List<OrderResponse>> getMyOrders(HttpServletRequest httpRequest) {
      String userEmail = httpRequest.getHeader("X-User-Email");
      return ResponseEntity.ok(orderService.getOrdersByUser(userEmail));
   }
}
