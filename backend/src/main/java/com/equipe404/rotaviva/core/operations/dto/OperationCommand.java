package com.equipe404.rotaviva.core.operations.dto;

import com.equipe404.rotaviva.core.operations.enums.OperationAction;

import java.util.Map;
import java.util.Objects;

/**
 * Identidade de um comando idempotente: ação e dados relevantes. O hash é calculado sobre uma
 * representação estável (chaves ordenadas), independente da ordem das propriedades do JSON recebido.
 */
public record OperationCommand(OperationAction action, Long authorId, Map<String, Object> data) {

    public OperationCommand {
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(authorId, "authorId");
        data = Map.copyOf(data);
    }
}
