package com.equipe404.rotaviva.core.inventory.dto;

import com.equipe404.rotaviva.core.inventory.enums.MovementType;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.Instant;
import java.util.UUID;

public record StockMovementQuery(
        @Parameter(description = "Filtra pelo centro") UUID centerId,
        @Parameter(description = "Filtra pelo recurso") UUID resourceId,
        @Parameter(description = "Filtra pelo tipo") MovementType type,
        @Parameter(description = "Registradas a partir de (ISO-8601, inclusive)", example = "2026-11-01T00:00:00Z")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
        @Parameter(description = "Registradas até (ISO-8601, inclusive)", example = "2026-11-30T23:59:59Z")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
        @Parameter(description = "Página, começando em 0 (padrão 0)") @Min(0) Integer page,
        @Parameter(description = "Itens por página, de 1 a 100 (padrão 20)") @Min(1) @Max(100) Integer size,
        @Parameter(description = "Ordem por data de registro: ASC ou DESC (padrão DESC)") Sort.Direction direction
) {
}
