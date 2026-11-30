package com.equipe404.rotaviva.core.needs.dto;

import com.equipe404.rotaviva.core.needs.enums.NeedPriority;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.util.UUID;

@Schema(description = "Registro da necessidade de um recurso em um centro")
public record NeedCreateRequest(
        @Schema(example = "3f1c2b9e-8a4d-4c1e-9f2a-6b7d8e9f0a1b")
        @NotNull UUID centerId,
        @Schema(example = "20000000-0000-4000-8000-000000000001")
        @NotNull UUID resourceId,
        @Schema(description = "Quantidade desejada no centro", example = "300")
        @NotNull @PositiveOrZero Integer target,
        @Schema(description = "Quantidade que o centro preserva para uso próprio", example = "50")
        @NotNull @PositiveOrZero Integer minimumReserve,
        @Schema(description = "Prioridade de atendimento", example = "ALTA")
        @NotNull NeedPriority priority
) {
}
