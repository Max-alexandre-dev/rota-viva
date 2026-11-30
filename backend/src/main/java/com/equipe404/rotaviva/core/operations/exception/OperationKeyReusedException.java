package com.equipe404.rotaviva.core.operations.exception;

import com.equipe404.rotaviva.infra.exception.ConflictException;

import java.util.UUID;

/** Chave idempotente reutilizada com outro comando (ação, autor, alvo ou dados). */
public class OperationKeyReusedException extends ConflictException {

    public OperationKeyReusedException(UUID operationId) {
        super("A chave idempotente " + operationId + " já foi usada com outro conteúdo");
    }
}
