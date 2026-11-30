package com.equipe404.rotaviva.core.coordinators.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Access token emitido no cadastro ou no login do coordenador")
public record CoordinatorAuthResponse(
        @Schema(description = "JWT a enviar em `Authorization: Bearer <token>`")
        String accessToken,
        @Schema(example = "Bearer")
        String tokenType,
        @Schema(description = "Validade do token em segundos", example = "3600")
        long expiresIn,
        @Schema(description = "Data e hora de expiração (UTC)", example = "2026-11-30T21:00:00Z")
        Instant expiresAt,
        @Schema(description = "Coordenador autenticado")
        CoordinatorResponse coordinator
) {
}
