package com.equipe404.rotaviva.core.needs.service;

import com.equipe404.rotaviva.core.needs.dto.NeedIndicators;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NeedCalculatorTest {

    private final NeedCalculator calculator = new NeedCalculator();

    @Test
    void offerableRespectsReservedAndMinimumReserve() {
        NeedIndicators origin = calculator.calculate(500, 0, 0, 0, 200);

        assertThat(origin.offerable()).isEqualTo(300);
        assertThat(origin.physicalDeficit()).isZero();
        assertThat(origin.plannableDeficit()).isZero();
        assertThat(origin.belowMinimumReserve()).isFalse();

        assertThat(calculator.calculate(500, 250, 0, 0, 200).offerable()).isEqualTo(50);
        assertThat(calculator.calculate(500, 300, 0, 0, 200).offerable()).isZero();
    }

    @Test
    void separatesPhysicalAndPlannableDeficit() {
        NeedIndicators destination = calculator.calculate(20, 0, 150, 300, 0);

        assertThat(destination.physicalDeficit()).isEqualTo(280);
        assertThat(destination.plannableDeficit()).isEqualTo(130);
        assertThat(destination.offerable()).isEqualTo(20);
        assertThat(destination.committedIncoming()).isEqualTo(150);

        NeedIndicators overcommitted = calculator.calculate(20, 0, 400, 300, 0);
        assertThat(overcommitted.physicalDeficit()).isEqualTo(280);
        assertThat(overcommitted.plannableDeficit()).isZero();
    }

    @Test
    void flagsExistingCommitmentsBeyondMinimumReserveWithoutNegativeValues() {
        NeedIndicators indicators = calculator.calculate(100, 80, 0, 50, 40);

        assertThat(indicators.offerable()).isZero();
        assertThat(indicators.belowMinimumReserve()).isTrue();
        assertThat(indicators.reserved()).isEqualTo(80);
        assertThat(indicators.physicalDeficit()).isZero();
    }

    @Test
    void handlesExtremeValues() {
        NeedIndicators indicators = calculator.calculate(0, 0, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE);

        assertThat(indicators.physicalDeficit()).isEqualTo(Integer.MAX_VALUE);
        assertThat(indicators.plannableDeficit()).isZero();
        assertThat(indicators.offerable()).isZero();
    }
}
