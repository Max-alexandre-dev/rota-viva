package com.equipe404.rotaviva.core.inventory.exception;

import com.equipe404.rotaviva.infra.exception.ConflictException;

public class StockQuantityLimitException extends ConflictException {

    public StockQuantityLimitException() {
        super("A movimentação excede a quantidade máxima suportada pelo saldo");
    }
}
