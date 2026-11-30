package com.equipe404.rotaviva.core.inventory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Objects;
import java.util.UUID;

@Embeddable
public record StockBalanceId(
        @Column(name = "center_id", nullable = false, updatable = false) UUID centerId,
        @Column(name = "resource_id", nullable = false, updatable = false) UUID resourceId
) {
    public StockBalanceId {
        Objects.requireNonNull(centerId, "centerId");
        Objects.requireNonNull(resourceId, "resourceId");
    }
}
