package com.equipe404.rotaviva.core.inventory.enums;

/** Tipos de movimentação manual de estoque. */
public enum MovementType {
    /** Recebimento de doação ou compra: soma uma quantidade positiva ao físico. */
    ENTRADA,
    /** Correção de contagem: soma uma diferença positiva ou negativa ao físico. */
    AJUSTE
}
