package com.equipe404.rotaviva.infra.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties("app.auth")
public record AuthLimitProperties(@Valid @NotNull Login login, @Valid @NotNull Registration registration) {

    public record Login(@Min(1) int maxFailuresPerEmail, @Min(1) int maxFailuresPerIp,
                       @NotNull Duration window, @NotNull Duration lockout) {
    }

    public record Registration(@Min(1) int maxPerIp, @NotNull Duration window) {
    }
}
