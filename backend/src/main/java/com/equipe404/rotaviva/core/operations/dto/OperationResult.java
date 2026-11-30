package com.equipe404.rotaviva.core.operations.dto;

/**
 * Resultado de uma escrita idempotente.
 *
 * @param body     resposta confirmada
 * @param status   status HTTP registrado na primeira execução
 * @param replayed {@code true} quando a resposta veio de uma operação já processada
 */
public record OperationResult<T>(T body, int status, boolean replayed) {
}
