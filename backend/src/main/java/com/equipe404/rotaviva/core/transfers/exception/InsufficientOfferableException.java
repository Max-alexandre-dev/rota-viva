package com.equipe404.rotaviva.core.transfers.exception;

import com.equipe404.rotaviva.infra.exception.ConflictException;

public class InsufficientOfferableException extends ConflictException {

    public InsufficientOfferableException(int offerable, int requested) {
        super("A origem tem " + offerable + " ofertáveis após reservado e reserva mínima; solicitado " + requested);
    }
}
