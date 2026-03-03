package com.microservice.gateway.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Global Logging Filter.
 * Logs each request method, path, status code, and duration.
 * Runs before all other filters.
 */
@Component
public class LoggingFilter implements GlobalFilter, Ordered {

   private static final Logger log = LoggerFactory.getLogger(LoggingFilter.class);

   @Override
   public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
      ServerHttpRequest request = exchange.getRequest();
      long startTime = System.currentTimeMillis();

      log.info("[Gateway] --> {} {} | RemoteAddr: {}",
            request.getMethod(),
            request.getPath().value(),
            request.getRemoteAddress());

      return chain.filter(exchange).then(Mono.fromRunnable(() -> {
         long duration = System.currentTimeMillis() - startTime;
         log.info("[Gateway] <-- {} {} | Status: {} | Duration: {}ms",
               request.getMethod(),
               request.getPath().value(),
               exchange.getResponse().getStatusCode(),
               duration);
      }));
   }

   @Override
   public int getOrder() {
      return -2; // Highest priority — logs before anything else
   }
}
