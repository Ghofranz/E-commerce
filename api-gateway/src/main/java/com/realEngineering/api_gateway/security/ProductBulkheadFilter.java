package com.realEngineering.api_gateway.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.concurrent.Semaphore;

@Component
@Order(2)
public class ProductBulkheadFilter extends OncePerRequestFilter {

    private static final int MAX_CONCURRENT_PRODUCT_REQUESTS = 2;

    private final Semaphore productSemaphore =
            new Semaphore(MAX_CONCURRENT_PRODUCT_REQUESTS);

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String path = request.getRequestURI();

        if (!path.startsWith("/api/products/slow")) {
            filterChain.doFilter(request, response);
            return;
        }

        boolean permitAcquired = productSemaphore.tryAcquire();

        if (!permitAcquired) {
            response.setStatus(429);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write("""
                    {
                      "service": "api-gateway",
                      "status": "BULKHEAD_REJECTED",
                      "message": "Too many concurrent requests to product-service",
                      "timestamp": "%s"
                    }
                    """.formatted(Instant.now().toString()));
            return;
        }

        try {
            filterChain.doFilter(request, response);
        } finally {
            productSemaphore.release();
        }
    }
}