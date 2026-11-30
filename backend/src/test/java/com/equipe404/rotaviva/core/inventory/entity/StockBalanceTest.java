package com.equipe404.rotaviva.core.inventory.entity;

import com.equipe404.rotaviva.core.inventory.exception.InsufficientAvailableStockException;
import com.equipe404.rotaviva.core.inventory.exception.InsufficientStockException;
import com.equipe404.rotaviva.core.inventory.exception.ReservationReleaseException;
import com.equipe404.rotaviva.core.inventory.exception.StockAdjustmentBelowReservedException;
import com.equipe404.rotaviva.core.inventory.exception.StockQuantityLimitException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StockBalanceTest {

    @Test
    void adjustsOnlyOnHand() {
        StockBalance balance = balance(10, 4);

        balance.adjustOnHand(5);
        balance.adjustOnHand(-7);

        assertThat(balance.getOnHand()).isEqualTo(8);
        assertThat(balance.getReserved()).isEqualTo(4);
        assertThat(balance.available()).isEqualTo(4);
    }

    @Test
    void rejectsNegativeOnHand() {
        StockBalance balance = balance(5, 0);

        assertThatThrownBy(() -> balance.adjustOnHand(-6)).isInstanceOf(InsufficientStockException.class);
        assertThat(balance.getOnHand()).isEqualTo(5);

        balance.adjustOnHand(-5);
        assertThat(balance.getOnHand()).isZero();
    }

    @Test
    void rejectsOnHandBelowReserved() {
        StockBalance balance = balance(10, 6);

        assertThatThrownBy(() -> balance.adjustOnHand(-5))
                .isInstanceOf(StockAdjustmentBelowReservedException.class);
        assertThat(balance.getOnHand()).isEqualTo(10);
    }

    @Test
    void rejectsOverflow() {
        StockBalance balance = balance(1, 0);

        assertThatThrownBy(() -> balance.adjustOnHand(Integer.MAX_VALUE))
                .isInstanceOf(StockQuantityLimitException.class);
        assertThat(balance.getOnHand()).isEqualTo(1);
    }

    @Test
    void reservesAndReleasesWithoutChangingOnHand() {
        StockBalance balance = balance(10, 0);

        balance.reserve(6);
        assertThat(balance.getReserved()).isEqualTo(6);
        assertThat(balance.available()).isEqualTo(4);
        assertThatThrownBy(() -> balance.reserve(5)).isInstanceOf(InsufficientAvailableStockException.class);
        assertThatThrownBy(() -> balance.reserve(0)).isInstanceOf(IllegalArgumentException.class);

        balance.release(6);
        assertThat(balance.getReserved()).isZero();
        assertThatThrownBy(() -> balance.release(1)).isInstanceOf(ReservationReleaseException.class);
        assertThat(balance.getOnHand()).isEqualTo(10);
    }

    private static StockBalance balance(int onHand, int reserved) {
        StockBalance balance = new StockBalance();
        ReflectionTestUtils.setField(balance, "onHand", onHand);
        ReflectionTestUtils.setField(balance, "reserved", reserved);
        return balance;
    }
}
