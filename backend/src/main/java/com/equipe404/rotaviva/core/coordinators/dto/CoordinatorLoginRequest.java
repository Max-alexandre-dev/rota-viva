package com.equipe404.rotaviva.core.coordinators.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Credenciais do coordenador")
public record CoordinatorLoginRequest(
        @Schema(description = "E-mail do coordenador; espaços e maiúsculas são ignorados",
                example = "ana.souza@example.org")
        @NotBlank @Size(max = 254) String email,
        @Schema(description = "Senha", example = "senha-forte-123", accessMode = Schema.AccessMode.WRITE_ONLY)
        @NotBlank @Size(max = 72) String password
) {

    @Override
    public String toString() {
        return "CoordinatorLoginRequest[email=" + email + "]";
    }
}
