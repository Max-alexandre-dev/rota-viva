package com.equipe404.rotaviva.core.transfers.exception;

import com.equipe404.rotaviva.infra.exception.ConflictException;

public class InsufficientPlannableDeficitException extends ConflictException {

    public InsufficientPlannableDeficitException(int deficit, int requested) {
        super("O destino tem déficit planejável de " + deficit + "; solicitado " + requested);
    }
}
