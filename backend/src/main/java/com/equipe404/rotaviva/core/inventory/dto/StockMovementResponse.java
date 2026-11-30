package com.equipe404.rotaviva.core.inventory.dto;

import com.equipe404.rotaviva.core.inventory.enums.MovementType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "Movimentação registrada e saldo resultante")
public record StockMovementResponse(
        @Schema(example = "7b0e3a52-4f7e-4c8a-9d1e-2a3b4c5d6e7f")
        UUID id,
        UUID centerId,
        UUID resourceId,
        MovementType type,
        @Schema(description = "Variação aplicada ao físico", example = "120")
        int quantityDelta,
        @Schema(example = "Doação recebida da prefeitura")
        String reason,
        @Schema(description = "Chave idempotente da operação")
        UUID operationId,
        @Schema(description = "Data e hora do registro (UTC)", example = "2026-11-30T18:00:00Z")
        Instant createdAt,
        @Schema(description = "Saldo após a movimentação")
        StockBalanceResponse balance
) {
}
