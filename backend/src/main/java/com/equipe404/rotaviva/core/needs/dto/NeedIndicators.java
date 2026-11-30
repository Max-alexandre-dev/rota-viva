package com.equipe404.rotaviva.core.needs.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Indicadores calculados a partir do saldo e dos parâmetros da necessidade")
public record NeedIndicators(
        @Schema(description = "Estoque físico no centro", example = "120")
        int onHand,
        @Schema(description = "Quantidade reservada em transferências aprovadas ainda não retiradas", example = "20")
        int reserved,
        @Schema(description = "Entradas aprovadas ou em trânsito para o centro ainda não recebidas", example = "0")
        int committedIncoming,
        @Schema(description = "max(0, físico − reservado − reserva mínima)", example = "50")
        int offerable,
        @Schema(description = "max(0, meta − físico)", example = "180")
        int physicalDeficit,
        @Schema(description = "max(0, meta − físico − entradas comprometidas)", example = "180")
        int plannableDeficit,
        @Schema(description = "true quando físico − reservado já está abaixo da reserva mínima; "
                + "compromissos existentes são mantidos", example = "false")
        boolean belowMinimumReserve
) {
}
