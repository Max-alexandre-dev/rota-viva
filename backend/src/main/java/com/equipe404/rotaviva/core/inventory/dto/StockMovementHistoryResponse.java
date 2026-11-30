package com.equipe404.rotaviva.core.inventory.dto;

import com.equipe404.rotaviva.core.inventory.enums.MovementType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "Movimentação registrada no histórico")
public record StockMovementHistoryResponse(
        UUID id,
        UUID centerId,
        UUID resourceId,
        MovementType type,
        @Schema(example = "120")
        int quantityDelta,
        @Schema(example = "Doação recebida da prefeitura")
        String reason,
        @Schema(description = "Chave idempotente da operação")
        UUID operationId,
        @Schema(description = "Coordenador autor; nulo até a autenticação", nullable = true)
        Long coordinatorId,
        @Schema(description = "Data e hora do registro (UTC)", example = "2026-11-30T18:00:00Z")
        Instant createdAt
) {
}
