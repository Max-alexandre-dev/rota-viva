package com.equipe404.rotaviva.core.inventory.dto;

import com.equipe404.rotaviva.core.inventory.enums.MovementType;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class StockMovementRequestTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void acceptsValidQuantityForType() {
        assertThat(validate(MovementType.ENTRADA, 1)).isEmpty();
        assertThat(validate(MovementType.AJUSTE, -1)).isEmpty();
        assertThat(validate(MovementType.AJUSTE, 1)).isEmpty();
    }

    @Test
    void rejectsInvalidQuantityForTypeOnQuantityField() {
        assertQuantityError(validate(MovementType.ENTRADA, 0), "maior que zero");
        assertQuantityError(validate(MovementType.ENTRADA, -3), "maior que zero");
        assertQuantityError(validate(MovementType.AJUSTE, 0), "diferente de zero");
    }

    @Test
    void leavesMissingValuesToNotNull() {
        Set<ConstraintViolation<StockMovementRequest>> violations = validate(null, null);

        assertThat(violations).extracting(v -> v.getPropertyPath().toString())
                .containsExactlyInAnyOrder("type", "quantity");
        assertThat(violations).allMatch(v -> v.getMessage().equals(
                validate(MovementType.ENTRADA, null).iterator().next().getMessage()));
    }

    @Test
    void stripsReason() {
        assertThat(request(MovementType.ENTRADA, 1, "  Doação ").reason()).isEqualTo("Doação");
    }

    private Set<ConstraintViolation<StockMovementRequest>> validate(MovementType type, Integer quantity) {
        return validator.validate(request(type, quantity, "Motivo"));
    }

    private static StockMovementRequest request(MovementType type, Integer quantity, String reason) {
        return new StockMovementRequest(UUID.randomUUID(), UUID.randomUUID(), type, quantity, reason);
    }

    private static void assertQuantityError(Set<ConstraintViolation<StockMovementRequest>> violations, String text) {
        assertThat(violations).singleElement().satisfies(v -> {
            assertThat(v.getPropertyPath().toString()).isEqualTo("quantity");
            assertThat(v.getMessage()).contains(text);
        });
    }
}
