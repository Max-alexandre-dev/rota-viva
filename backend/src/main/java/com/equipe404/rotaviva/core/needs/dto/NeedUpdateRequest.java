package com.equipe404.rotaviva.core.needs.dto;

import com.equipe404.rotaviva.core.needs.enums.NeedPriority;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

@Schema(description = "Atualização dos parâmetros da necessidade; centro e recurso não mudam")
public record NeedUpdateRequest(
        @Schema(description = "Quantidade desejada no centro", example = "300")
        @NotNull @PositiveOrZero Integer target,
        @Schema(description = "Quantidade que o centro preserva para uso próprio", example = "50")
        @NotNull @PositiveOrZero Integer minimumReserve,
        @Schema(description = "Prioridade de atendimento", example = "MEDIA")
        @NotNull NeedPriority priority
) {
}
