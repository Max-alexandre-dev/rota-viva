package com.equipe404.rotaviva.core.transfers.dto;

import com.equipe404.rotaviva.core.transfers.enums.TransferEventType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Schema(description = "Evento do histórico de uma transferência")
public record TransferEventResponse(
        UUID id,
        TransferEventType type,
        @Schema(description = "Chave idempotente da operação que gerou o evento")
        UUID operationId,
        @Schema(description = "Coordenador autor; nulo até a autenticação", nullable = true)
        Long coordinatorId,
        @Schema(description = "Dados do evento, como quantidade, motivo e saldos antes/depois")
        Map<String, Object> metadata,
        @Schema(description = "Data e hora do evento (UTC)", example = "2026-11-30T18:00:00Z")
        Instant createdAt
) {
}
