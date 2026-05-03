package com.realEngineering.api_gateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
public class FallbackController {

    @GetMapping("/fallback/products")
    public ResponseEntity<Map<String, Object>> productFallback() {
        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "service", "api-gateway",
                        "status", "FALLBACK",
                        "message", "Product service is temporarily unavailable",
                        "timestamp", Instant.now().toString()
                ));
    }
}