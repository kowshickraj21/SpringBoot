package com.example.auction.config;

import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.*;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.*;

@Configuration
public class OpenApiConfig {
    @Bean
    OpenAPI auctionOpenAPI() {
        return new OpenAPI()
                .info(new Info().title("Auction Management API")
                        .description("REST API for user accounts, auctions, bids, and results.")
                        .version("1.0.0"))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")));
    }

    @Bean
    OpenApiCustomizer standardErrorResponses() {
        return openApi -> openApi.getPaths().values().forEach(path ->
                path.readOperations().forEach(operation -> {
                    operation.getResponses().putIfAbsent("400",
                            new ApiResponse().description("Invalid request or validation failure"));
                    operation.getResponses().putIfAbsent("401",
                            new ApiResponse().description("Authentication is missing or invalid"));
                    operation.getResponses().putIfAbsent("403",
                            new ApiResponse().description("The authenticated user lacks permission"));
                    operation.getResponses().putIfAbsent("404",
                            new ApiResponse().description("The requested resource was not found"));
                    operation.getResponses().putIfAbsent("409",
                            new ApiResponse().description("The request conflicts with resource state"));
                    operation.getResponses().putIfAbsent("500",
                            new ApiResponse().description("Unexpected server error"));
                }));
    }
}
