package com.equipe404.rotaviva.core.needs.dto;

import com.equipe404.rotaviva.core.needs.enums.NeedPriority;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "Necessidade registrada com indicadores calculados")
public record NeedResponse(
        @Schema(example = "5a6b7c8d-1e2f-4a3b-9c4d-5e6f7a8b9c0d")
        UUID id,
        UUID centerId,
        UUID resourceId,
        @Schema(example = "300")
        int target,
        @Schema(example = "50")
        int minimumReserve,
        NeedPriority priority,
        @Schema(description = "Data e hora da última alteração (UTC)", example = "2026-11-30T18:00:00Z")
        Instant updatedAt,
        NeedIndicators indicators
) {
}
