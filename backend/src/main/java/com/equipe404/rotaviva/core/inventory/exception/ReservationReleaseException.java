package com.equipe404.rotaviva.core.inventory.exception;

import com.equipe404.rotaviva.infra.exception.ConflictException;

public class ReservationReleaseException extends ConflictException {

    public ReservationReleaseException(int reserved, int requested) {
        super("Não é possível liberar " + requested + " da reserva (reservado: " + reserved + ")");
    }
}
