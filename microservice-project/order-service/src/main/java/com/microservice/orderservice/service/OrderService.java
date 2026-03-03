package com.microservice.orderservice.service;

import com.microservice.orderservice.client.ProductClient;
import com.microservice.orderservice.client.ProductResponse;
import com.microservice.orderservice.dto.OrderRequest;
import com.microservice.orderservice.dto.OrderResponse;
import com.microservice.orderservice.entity.Order;
import com.microservice.orderservice.entity.OrderStatus;
import com.microservice.orderservice.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

   private final OrderRepository orderRepository;
   private final ProductClient productClient;

   public OrderResponse createOrder(OrderRequest request, String userEmail) {
      // Fetch product details from product-service via Feign
      ProductResponse product = productClient.getProductById(request.getProductId());
      BigDecimal totalPrice = product.getPrice().multiply(BigDecimal.valueOf(request.getQuantity()));

      Order order = Order.builder()
            .productId(request.getProductId())
            .userEmail(userEmail)
            .quantity(request.getQuantity())
            .totalPrice(totalPrice)
            .status(OrderStatus.PENDING)
            .build();

      Order saved = orderRepository.save(order);
      log.info("Created order: id={} for user={} product={}", saved.getId(), userEmail, request.getProductId());
      return toResponse(saved);
   }

   public List<OrderResponse> getAllOrders() {
      return orderRepository.findAll().stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
   }

   public OrderResponse getOrderById(Long id) {
      return toResponse(findById(id));
   }

   public OrderResponse updateOrder(Long id, OrderRequest request) {
      Order order = findById(id);
      ProductResponse product = productClient.getProductById(request.getProductId());
      BigDecimal totalPrice = product.getPrice().multiply(BigDecimal.valueOf(request.getQuantity()));

      order.setProductId(request.getProductId());
      order.setQuantity(request.getQuantity());
      order.setTotalPrice(totalPrice);

      log.info("Updated order: id={}", id);
      return toResponse(orderRepository.save(order));
   }

   public void deleteOrder(Long id) {
      if (!orderRepository.existsById(id)) {
         throw new RuntimeException("Order not found with id: " + id);
      }
      orderRepository.deleteById(id);
      log.info("Deleted order: id={}", id);
   }

   public List<OrderResponse> getOrdersByUser(String userEmail) {
      return orderRepository.findByUserEmail(userEmail).stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
   }

   private Order findById(Long id) {
      return orderRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Order not found with id: " + id));
   }

   private OrderResponse toResponse(Order o) {
      return OrderResponse.builder()
            .id(o.getId())
            .productId(o.getProductId())
            .userEmail(o.getUserEmail())
            .quantity(o.getQuantity())
            .totalPrice(o.getTotalPrice())
            .status(o.getStatus().name())
            .createdAt(o.getCreatedAt())
            .updatedAt(o.getUpdatedAt())
            .build();
   }
}
