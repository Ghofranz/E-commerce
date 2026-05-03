package com.realEngineering.product_service.controller;

import com.realEngineering.product_service.dto.ProductResponse;
import com.realEngineering.product_service.service.ProductService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
public class ProductController {

    private final ProductService productService;
    private final String serverPort;
    private final String instanceName;

    public ProductController(
            ProductService productService,
            @Value("${server.port}") String serverPort,
            @Value("${app.instance-name}") String instanceName
    ) {
        this.productService = productService;
        this.serverPort = serverPort;
        this.instanceName = instanceName;
    }

    @GetMapping("/api/products/ping")
    public Map<String, String> ping() {
        return Map.of(
                "service", "product-service",
                "instance", instanceName,
                "port", serverPort,
                "status", "UP",
                "timestamp", Instant.now().toString()
        );
    }

    @GetMapping("/api/products")
    public List<ProductResponse> findAllProducts() {
        return productService.findAllProducts();
    }

    @GetMapping("/api/products/slow")
    public Map<String, Object> slowProducts() {
        return productService.simulateSlowResponse(instanceName, serverPort);
    }



}