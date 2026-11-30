package com.equipe404.rotaviva.infra.pagination;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

@Schema(description = "Página de resultados")
public record PageResponse<T>(
        List<T> content,
        @Schema(description = "Índice da página, começando em 0", example = "0")
        int page,
        @Schema(description = "Tamanho da página", example = "20")
        int size,
        @Schema(example = "42")
        long totalElements,
        @Schema(example = "3")
        int totalPages
) {
    public static <E, T> PageResponse<T> of(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(page.getContent().stream().map(mapper).toList(), page.getNumber(),
                page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
