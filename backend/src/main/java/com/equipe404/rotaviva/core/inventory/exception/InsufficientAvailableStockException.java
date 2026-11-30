package com.equipe404.rotaviva.core.inventory.exception;

import com.equipe404.rotaviva.infra.exception.ConflictException;

public class InsufficientAvailableStockException extends ConflictException {

    public InsufficientAvailableStockException(int available, int requested) {
        super("Saldo disponível insuficiente para reservar " + requested + " (disponível: " + available + ")");
    }
}
