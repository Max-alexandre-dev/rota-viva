package com.equipe404.rotaviva.core.dashboard.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Contagens das necessidades registradas")
public record NeedSummary(
        @Schema(example = "12")
        long total,
        @Schema(description = "Necessidades com déficit planejável positivo", example = "4")
        long withPlannableDeficit,
        @Schema(description = "Centros/recursos com físico − reservado abaixo da reserva mínima", example = "1")
        long belowMinimumReserve
) {
}
