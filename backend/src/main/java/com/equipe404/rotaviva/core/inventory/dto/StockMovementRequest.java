package com.equipe404.rotaviva.core.inventory.dto;

import com.equipe404.rotaviva.core.inventory.enums.MovementType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

@Schema(description = "Entrada ou ajuste manual de estoque")
@ValidMovementQuantity
public record StockMovementRequest(
        @Schema(description = "Centro do saldo", example = "3f1c2b9e-8a4d-4c1e-9f2a-6b7d8e9f0a1b")
        @NotNull UUID centerId,
        @Schema(description = "Recurso do saldo", example = "20000000-0000-4000-8000-000000000001")
        @NotNull UUID resourceId,
        @Schema(description = "ENTRADA soma uma quantidade positiva; AJUSTE soma uma diferença positiva ou negativa")
        @NotNull MovementType type,
        @Schema(description = "Quantidade inteira: maior que zero para ENTRADA, diferente de zero para AJUSTE",
                example = "120")
        @NotNull Integer quantity,
        @Schema(description = "Motivo registrado no histórico; salvo sem espaços nas pontas",
                example = "Doação recebida da prefeitura")
        @NotBlank @Size(max = 500) String reason
) {
    public StockMovementRequest {
        reason = reason == null ? null : reason.strip();
    }
}
