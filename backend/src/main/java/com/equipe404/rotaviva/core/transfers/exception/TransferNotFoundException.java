package com.equipe404.rotaviva.core.transfers.exception;

import com.equipe404.rotaviva.infra.exception.NotFoundException;

import java.util.UUID;

public class TransferNotFoundException extends NotFoundException {

    public TransferNotFoundException(UUID id) {
        super("Transferência " + id + " não encontrada");
    }
}
