package com.soa.workflow.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI/Swagger configuration with Bearer JWT authentication.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "SOA Lab 6 - Dịch vụ Điều phối Quy trình Bán hàng (Sales Workflow Orchestrator)",
                version = "1.0",
                description = "Task/Orchestration Service kết nối quy trình bán hàng chuẩn SOA qua Auth (8080), Product (8081), Order (8082) và Reporting (8083)"
        ),
        security = @SecurityRequirement(name = "BearerAuth")
)
@SecurityScheme(
        name = "BearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Nhập JWT token thu được từ POST /api/workflow/auth/login hoặc POST http://localhost:8080/login"
)
public class OpenApiConfig {
}
