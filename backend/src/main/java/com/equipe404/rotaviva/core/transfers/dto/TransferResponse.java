package com.equipe404.rotaviva.core.transfers.dto;

import com.equipe404.rotaviva.core.transfers.enums.TransferStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "Transferência registrada")
public record TransferResponse(
        @Schema(example = "9b2d1f3e-4c5a-4b6d-8e7f-0a1b2c3d4e5f")
        UUID id,
        UUID originCenterId,
        UUID destinationCenterId,
        UUID resourceId,
        @Schema(example = "150")
        int quantity,
        TransferStatus status,
        String reason,
        @Schema(description = "Data e hora da criação (UTC)", example = "2026-11-30T18:00:00Z")
        Instant createdAt
) {
}
