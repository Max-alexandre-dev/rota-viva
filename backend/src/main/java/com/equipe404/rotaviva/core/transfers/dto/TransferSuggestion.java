package com.equipe404.rotaviva.core.transfers.dto;

import com.equipe404.rotaviva.core.needs.enums.NeedPriority;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Sugestão de transferência; não reserva nem altera estoque")
public record TransferSuggestion(
        UUID originCenterId,
        UUID destinationCenterId,
        UUID resourceId,
        @Schema(example = "150")
        int quantity,
        NeedPriority destinationPriority,
        @Schema(description = "Ofertável da origem antes desta sugestão", example = "300")
        int originOfferable,
        @Schema(description = "Déficit planejável do destino antes desta sugestão", example = "150")
        int destinationPlannableDeficit,
        @Schema(example = "Origem preserva reserva mínima de 200 (ofertável 300); destino com prioridade ALTA "
                + "e déficit planejável de 150")
        String reason
) {
}
