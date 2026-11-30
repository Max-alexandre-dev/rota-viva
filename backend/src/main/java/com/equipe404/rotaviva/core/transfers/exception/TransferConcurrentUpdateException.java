package com.equipe404.rotaviva.core.transfers.exception;

import com.equipe404.rotaviva.infra.exception.ConflictException;

import java.util.UUID;

public class TransferConcurrentUpdateException extends ConflictException {

    public TransferConcurrentUpdateException(UUID id, Throwable cause) {
        super("A transferência " + id + " ou seus saldos estão sendo alterados por outra operação; tente novamente",
                cause);
    }
}
