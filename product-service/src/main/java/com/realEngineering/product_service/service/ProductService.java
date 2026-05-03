package com.realEngineering.product_service.service;

import com.realEngineering.product_service.dto.ProductResponse;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class ProductService {

    public List<ProductResponse> findAllProducts() {
        return List.of(
                new ProductResponse(1L, "Laptop", 2500.0),
                new ProductResponse(2L, "Phone", 1200.0),
                new ProductResponse(3L, "Headphones", 300.0)
        );
    }

//simulate slow response for the bulkhead
    public Map<String, Object> simulateSlowResponse(String instanceName, String serverPort) {
        try {
            Thread.sleep(10000);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Slow product request was interrupted", exception);
        }

        return Map.of(
                "service", "product-service",
                "instance", instanceName,
                "port", serverPort,
                "status", "SLOW_RESPONSE_COMPLETED",
                "timestamp", Instant.now().toString()
        );
    }
}