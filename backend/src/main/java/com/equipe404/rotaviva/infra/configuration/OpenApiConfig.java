package com.equipe404.rotaviva.infra.configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;


@Configuration
@OpenAPIDefinition(info = @Info(
        title = "Rota Viva API",
        version = "1.8.0",
        description = "API de gestão de recursos e transferências entre centros de apoio"
), security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
@SecurityScheme(name = OpenApiConfig.BEARER_AUTH, type = SecuritySchemeType.HTTP, scheme = "bearer",
        bearerFormat = "JWT",
        description = "Access token obtido no cadastro (POST /api/v1/coordinators) ou no login (POST /api/v1/coordinators/login)")
public class OpenApiConfig {

    public static final String BEARER_AUTH = "bearerAuth";
}
