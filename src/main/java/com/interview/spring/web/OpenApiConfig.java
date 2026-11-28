package com.interview.spring.web;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger UI at http://localhost:8080/swagger-ui.html.
 * Click "Authorize" and either paste a JWT (bearerAuth) from POST /api/auth/login, or use basicAuth.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "Spring Boot Interview Lab API", version = "1.0",
                description = "Hands-on endpoints for every Spring Boot interview topic. "
                        + "Users: admin/admin123 (ADMIN), user/user123 (USER)."),
        security = {@SecurityRequirement(name = "bearerAuth"), @SecurityRequirement(name = "basicAuth")})
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
@SecurityScheme(name = "basicAuth", type = SecuritySchemeType.HTTP, scheme = "basic")
public class OpenApiConfig {
}
