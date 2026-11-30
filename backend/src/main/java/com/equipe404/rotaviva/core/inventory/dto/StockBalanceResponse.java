package com.equipe404.rotaviva.core.inventory.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Saldo de um recurso em um centro")
public record StockBalanceResponse(
        @Schema(example = "3f1c2b9e-8a4d-4c1e-9f2a-6b7d8e9f0a1b")
        UUID centerId,
        @Schema(example = "20000000-0000-4000-8000-000000000001")
        UUID resourceId,
        @Schema(description = "Quantidade fisicamente registrada no centro", example = "500")
        int onHand,
        @Schema(description = "Quantidade comprometida em transferências aprovadas ainda não retiradas", example = "200")
        int reserved,
        @Schema(description = "Físico menos reservado; não desconta a reserva mínima", example = "300")
        int available
) {
}
