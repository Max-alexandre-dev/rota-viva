package com.equipe404.rotaviva.core.inventory.exception;

import com.equipe404.rotaviva.infra.exception.ConflictException;

/**
 * Ajuste que deixaria o físico abaixo do reservado. Recusado enquanto a política de contagem menor que a reserva
 * (decisão pendente P03) não for definida.
 */
public class StockAdjustmentBelowReservedException extends ConflictException {

    public StockAdjustmentBelowReservedException(int resultingOnHand, int reserved) {
        super("O ajuste deixaria o estoque físico (" + resultingOnHand + ") abaixo do reservado (" + reserved
                + ") em transferências aprovadas");
    }
}
