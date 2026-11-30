package com.equipe404.rotaviva.infra.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties("app.jwt")
public record JwtProperties(
        @NotNull(message = "defina JWT_SECRET com pelo menos 32 caracteres")
        @Size(min = 32, message = "defina JWT_SECRET com pelo menos 32 caracteres")
        String secret,
        @NotBlank String issuer,
        @NotBlank String audience,
        @NotNull Duration expiration,
        @NotNull Duration clockSkew
) {

    @Override
    public String toString() {
        return "JwtProperties[issuer=" + issuer + ", audience=" + audience + ", expiration=" + expiration + "]";
    }
}
