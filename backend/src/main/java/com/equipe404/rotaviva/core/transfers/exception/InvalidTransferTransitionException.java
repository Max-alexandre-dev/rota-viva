package com.equipe404.rotaviva.core.transfers.exception;

import com.equipe404.rotaviva.core.transfers.enums.TransferStatus;
import com.equipe404.rotaviva.infra.exception.ConflictException;

import java.util.UUID;

public class InvalidTransferTransitionException extends ConflictException {

    public InvalidTransferTransitionException(UUID id, TransferStatus current, TransferStatus target) {
        super("Transferência " + id + " está " + current + " e não pode passar para " + target);
    }
}
