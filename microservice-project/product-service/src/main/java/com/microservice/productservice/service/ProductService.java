package com.microservice.productservice.service;

import com.microservice.productservice.dto.ProductRequest;
import com.microservice.productservice.dto.ProductResponse;
import com.microservice.productservice.entity.Product;
import com.microservice.productservice.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductService {

   private final ProductRepository productRepository;

   public ProductResponse createProduct(ProductRequest request) {
      Product product = Product.builder()
            .name(request.getName())
            .description(request.getDescription())
            .price(request.getPrice())
            .quantity(request.getQuantity())
            .build();
      Product saved = productRepository.save(product);
      log.info("Created product: id={} name={}", saved.getId(), saved.getName());
      return toResponse(saved);
   }

   public List<ProductResponse> getAllProducts() {
      return productRepository.findAll().stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
   }

   public ProductResponse getProductById(Long id) {
      return toResponse(findById(id));
   }

   public ProductResponse updateProduct(Long id, ProductRequest request) {
      Product product = findById(id);
      product.setName(request.getName());
      product.setDescription(request.getDescription());
      product.setPrice(request.getPrice());
      product.setQuantity(request.getQuantity());
      log.info("Updated product: id={}", id);
      return toResponse(productRepository.save(product));
   }

   public void deleteProduct(Long id) {
      if (!productRepository.existsById(id)) {
         throw new RuntimeException("Product not found with id: " + id);
      }
      productRepository.deleteById(id);
      log.info("Deleted product: id={}", id);
   }

   private Product findById(Long id) {
      return productRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Product not found with id: " + id));
   }

   private ProductResponse toResponse(Product p) {
      return ProductResponse.builder()
            .id(p.getId())
            .name(p.getName())
            .description(p.getDescription())
            .price(p.getPrice())
            .quantity(p.getQuantity())
            .createdAt(p.getCreatedAt())
            .updatedAt(p.getUpdatedAt())
            .build();
   }
}
