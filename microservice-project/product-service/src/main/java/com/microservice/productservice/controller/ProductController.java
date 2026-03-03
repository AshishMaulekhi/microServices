package com.microservice.productservice.controller;

import com.microservice.productservice.dto.ProductRequest;
import com.microservice.productservice.dto.ProductResponse;
import com.microservice.productservice.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

   private final ProductService productService;

   @PostMapping
   public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
      return ResponseEntity.status(HttpStatus.CREATED).body(productService.createProduct(request));
   }

   @GetMapping
   public ResponseEntity<List<ProductResponse>> getAll() {
      return ResponseEntity.ok(productService.getAllProducts());
   }

   @GetMapping("/{id}")
   public ResponseEntity<ProductResponse> getById(@PathVariable Long id) {
      return ResponseEntity.ok(productService.getProductById(id));
   }

   @PutMapping("/{id}")
   public ResponseEntity<ProductResponse> update(@PathVariable Long id,
         @Valid @RequestBody ProductRequest request) {
      return ResponseEntity.ok(productService.updateProduct(id, request));
   }

   @DeleteMapping("/{id}")
   public ResponseEntity<Void> delete(@PathVariable Long id) {
      productService.deleteProduct(id);
      return ResponseEntity.noContent().build();
   }
}
