package com.realEngineering.product_service.dto;

public record ProductResponse(
        Long id,
        String name,
        double price
) {
}