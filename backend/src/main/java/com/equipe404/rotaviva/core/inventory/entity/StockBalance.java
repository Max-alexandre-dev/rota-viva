package com.equipe404.rotaviva.core.inventory.entity;

import com.equipe404.rotaviva.core.centers.entity.Center;
import com.equipe404.rotaviva.core.inventory.exception.InsufficientAvailableStockException;
import com.equipe404.rotaviva.core.inventory.exception.InsufficientStockException;
import com.equipe404.rotaviva.core.inventory.exception.ReservationReleaseException;
import com.equipe404.rotaviva.core.inventory.exception.StockAdjustmentBelowReservedException;
import com.equipe404.rotaviva.core.inventory.exception.StockQuantityLimitException;
import com.equipe404.rotaviva.core.resources.entity.Resource;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "stock_balance")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StockBalance {

    @EmbeddedId
    private StockBalanceId id;

    @Getter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "center_id", insertable = false, updatable = false,
            foreignKey = @ForeignKey(name = "fk_stock_balance_center"))
    private Center center;

    @Getter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resource_id", insertable = false, updatable = false,
            foreignKey = @ForeignKey(name = "fk_stock_balance_resource"))
    private Resource resource;

    @Column(name = "on_hand", nullable = false)
    private int onHand;

    @Column(name = "reserved", nullable = false)
    private int reserved;

    @Version
    @Column(name = "version", nullable = false)
    private int version;

    public int available() {
        return onHand - reserved;
    }

    public void reserve(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("A quantidade reservada deve ser positiva");
        }
        if (quantity > available()) {
            throw new InsufficientAvailableStockException(available(), quantity);
        }
        reserved += quantity;
    }

    public void release(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("A quantidade liberada deve ser positiva");
        }
        if (quantity > reserved) {
            throw new ReservationReleaseException(reserved, quantity);
        }
        reserved -= quantity;
    }

    public void adjustOnHand(int delta) {
        int newOnHand;
        try {
            newOnHand = Math.addExact(onHand, delta);
        } catch (ArithmeticException exception) {
            throw new StockQuantityLimitException();
        }
        if (newOnHand < 0) {
            throw new InsufficientStockException(onHand, delta);
        }
        if (newOnHand < reserved) {
            throw new StockAdjustmentBelowReservedException(newOnHand, reserved);
        }
        onHand = newOnHand;
    }
}
