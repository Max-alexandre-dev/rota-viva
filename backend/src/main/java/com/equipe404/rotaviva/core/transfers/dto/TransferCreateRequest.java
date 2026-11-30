package com.equipe404.rotaviva.core.transfers.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.UUID;

@Schema(description = "Proposta de transferência de um recurso entre centros")
@DifferentCenters
public record TransferCreateRequest(
        @Schema(description = "Centro que cede o recurso", example = "3f1c2b9e-8a4d-4c1e-9f2a-6b7d8e9f0a1b")
        @NotNull UUID originCenterId,
        @Schema(description = "Centro que recebe o recurso; diferente da origem",
                example = "7c9e6679-7425-40de-944b-e07fc1f90ae7")
        @NotNull UUID destinationCenterId,
        @Schema(example = "20000000-0000-4000-8000-000000000001")
        @NotNull UUID resourceId,
        @Schema(description = "Quantidade inteira positiva", example = "150")
        @NotNull @Positive Integer quantity,
        @Schema(description = "Justificativa; salva sem espaços nas pontas",
                example = "Origem preserva reserva mínima; destino tem déficit planejável de 150")
        @NotBlank @Size(max = 500) String reason
) {
    public TransferCreateRequest {
        reason = reason == null ? null : reason.strip();
    }
}
