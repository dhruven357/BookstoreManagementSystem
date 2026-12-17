package com.dhruven.bookstore.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class OpenAPIConfig
{
    @Bean
    public OpenAPI bookstoreOpenAPI()
    {
        return new OpenAPI()
                .info(new Info()
                        .title("Bookstore Management System API")
                        .version("1.0.0")
                        .description(
                            "REST API for managing books, users, "
                            + "orders, payments and inventory "
                            + "with JWT-based authentication."
                        )
                        .contact(new Contact()
                                .name("Dhruven Bhatol")
                        )
                )
                .components(new Components()
                        .addSecuritySchemes(
                            "bearerAuth",
                            new SecurityScheme()
                                .name("bearerAuth")
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                        )
                );
    }
}