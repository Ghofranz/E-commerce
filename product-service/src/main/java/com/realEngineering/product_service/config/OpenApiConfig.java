package com.realEngineering.product_service.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI productServiceOpenAPI() {
        Server nginxServer = new Server()
                .url("http://localhost:8080")
                .description("NGINX reverse proxy");

        return new OpenAPI()
                .servers(List.of(nginxServer))
                .info(new Info()
                        .title("Product Service API")
                        .version("v1")
                        .description("API documentation for the Product microservice"));
    }
}