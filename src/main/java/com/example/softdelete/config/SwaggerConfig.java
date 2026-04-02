package com.example.softdelete.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI softDeleteOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("Spring Boot Soft Delete API")
                .description(
                    "Demonstration of the **Logical Deletion Pattern** — an industry-standard approach " +
                    "to data management where records are never physically removed from the database.\n\n" +
                    "**Key Concept:** When a `DELETE` request is made, the `deleted_at` timestamp is set " +
                    "instead of removing the row. All standard queries are automatically filtered by " +
                    "`@SQLRestriction` to exclude soft-deleted records. Records can be fully restored.\n\n" +
                    "**Stack:** Spring Boot 3.4 · Hibernate 6 · Spring Data JPA · H2 · Lombok"
                )
                .version("1.0.0")
                .contact(new Contact()
                    .name("Soft Delete Demo Project")
                    .email("demo@example.com"))
                .license(new License()
                    .name("MIT License")
                    .url("https://opensource.org/licenses/MIT")))
            .servers(List.of(
                new Server()
                    .url("http://localhost:8080")
                    .description("Local Development Server")
            ));
    }
}
