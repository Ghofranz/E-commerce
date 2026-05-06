package com.realEngineering.api_gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

import java.net.URI;

import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.uri;
import static org.springframework.cloud.gateway.server.mvc.filter.CircuitBreakerFilterFunctions.circuitBreaker;
import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;
import static org.springframework.web.servlet.function.RequestPredicates.path;

@Configuration
public class GatewayRoutesConfig {

//    /api/products/slow
//    no circuit breaker
//    handled by bulkhead filter
//    sent to load balancer
    @Bean
    @Order(0)
    public RouterFunction<ServerResponse> productSlowRoute() {
        return route("product-slow-route")
                .route(path("/api/products/slow"), http())
                .before(uri("http://product-load-balancer:80"))
                .build();
    }
//    /api/products/**
//    sent to load balancer
//    has circuit breaker
//  if backend is down, send to fallback

    @Bean
    @Order(1)
    public RouterFunction<ServerResponse> productRoute() {
        return route("product-service-route")
                .route(path("/api/products/**"), http())
                .before(uri("http://product-load-balancer:80"))
                .filter(circuitBreaker(
                        "productCircuitBreaker",
                        URI.create("forward:/fallback/products")
                ))
                .build();
    }
}