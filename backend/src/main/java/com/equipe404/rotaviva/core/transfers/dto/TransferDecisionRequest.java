package com.equipe404.rotaviva.core.transfers.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Motivo da rejeição ou do cancelamento")
public record TransferDecisionRequest(
        @Schema(description = "Registrado no evento; salvo sem espaços nas pontas",
                example = "Destino recebeu doação direta")
        @NotBlank @Size(max = 500) String reason
) {
    public TransferDecisionRequest {
        reason = reason == null ? null : reason.strip();
    }
}
