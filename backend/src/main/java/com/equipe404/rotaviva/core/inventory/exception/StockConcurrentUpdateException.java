package com.equipe404.rotaviva.core.inventory.exception;

import com.equipe404.rotaviva.core.inventory.entity.StockBalanceId;
import com.equipe404.rotaviva.infra.exception.ConflictException;

/** Saldo bloqueado ou alterado por outra transação (falha de bloqueio, deadlock ou versão). */
public class StockConcurrentUpdateException extends ConflictException {

    public StockConcurrentUpdateException(StockBalanceId id, Throwable cause) {
        super("O saldo do recurso " + id.resourceId() + " no centro " + id.centerId()
                + " está sendo alterado por outra operação; tente novamente", cause);
    }
}
