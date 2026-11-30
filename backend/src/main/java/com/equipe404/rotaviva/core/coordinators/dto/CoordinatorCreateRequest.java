package com.equipe404.rotaviva.core.coordinators.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Locale;

@Schema(description = "Dados de criação de coordenador, com a senha de acesso")
public record CoordinatorCreateRequest(
        @Schema(description = "Nome do coordenador", example = "Ana Souza")
        @NotBlank @Size(max = 120) String name,
        @Schema(description = "E-mail único; salvo sem espaços nas pontas e em minúsculas",
                example = "ana.souza@example.org")
        @NotBlank @Email @Size(max = 254) String email,
        @Schema(description = "Senha de acesso, de 8 a 72 caracteres; armazenada apenas como hash",
                example = "senha-forte-123", accessMode = Schema.AccessMode.WRITE_ONLY)
        @NotBlank @Size(min = 8, max = 72) String password
) {
    public CoordinatorCreateRequest {
        name = name == null ? null : name.strip();
        email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }

    @Override
    public String toString() {
        return "CoordinatorCreateRequest[name=" + name + ", email=" + email + "]";
    }
}
