package com.equipe404.rotaviva.core.dashboard.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Totais de um recurso somados entre os centros")
public record ResourceTotals(
        UUID resourceId,
        @Schema(example = "620")
        long onHand,
        @Schema(example = "250")
        long reserved,
        @Schema(description = "Físico − reservado", example = "370")
        long available,
        @Schema(description = "Soma do ofertável dos centros", example = "300")
        long offerable,
        @Schema(description = "Transferências aprovadas ainda não recebidas", example = "250")
        long committedIncoming,
        @Schema(description = "Soma dos déficits físicos das necessidades", example = "430")
        long physicalDeficit,
        @Schema(description = "Soma dos déficits planejáveis das necessidades", example = "180")
        long plannableDeficit
) {
}
