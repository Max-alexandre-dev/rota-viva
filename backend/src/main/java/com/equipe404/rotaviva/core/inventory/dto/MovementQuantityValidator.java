package com.equipe404.rotaviva.core.inventory.dto;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class MovementQuantityValidator implements ConstraintValidator<ValidMovementQuantity, StockMovementRequest> {

    @Override
    public boolean isValid(StockMovementRequest request, ConstraintValidatorContext context) {
        if (request == null || request.type() == null || request.quantity() == null) {
            return true; // ausência tratada por @NotNull
        }
        String message = switch (request.type()) {
            case ENTRADA -> request.quantity() > 0 ? null : "deve ser maior que zero para ENTRADA";
            case AJUSTE -> request.quantity() != 0 ? null : "deve ser diferente de zero para AJUSTE";
        };
        if (message == null) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(message)
                .addPropertyNode("quantity")
                .addConstraintViolation();
        return false;
    }
}
