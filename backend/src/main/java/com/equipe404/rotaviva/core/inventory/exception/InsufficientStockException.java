package com.equipe404.rotaviva.core.inventory.exception;

import com.equipe404.rotaviva.infra.exception.ConflictException;

public class InsufficientStockException extends ConflictException {

    public InsufficientStockException(int onHand, int delta) {
        super("O ajuste de " + delta + " deixaria o estoque físico negativo (físico atual: " + onHand + ")");
    }
}
