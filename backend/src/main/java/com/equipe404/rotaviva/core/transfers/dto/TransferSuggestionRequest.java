package com.equipe404.rotaviva.core.transfers.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.util.UUID;

@Schema(description = "Parâmetros da simulação de sugestões")
public record TransferSuggestionRequest(
        @Schema(description = "Limita a um recurso; ausente considera todos",
                example = "20000000-0000-4000-8000-000000000001")
        UUID resourceId,
        @Schema(description = "Quantidade máxima de sugestões (1 a 100, padrão 10)", example = "10")
        @Min(1) @Max(100) Integer maxSuggestions
) {
}
