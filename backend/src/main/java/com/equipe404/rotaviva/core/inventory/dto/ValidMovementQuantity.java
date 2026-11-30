package com.equipe404.rotaviva.core.inventory.dto;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Valida a quantidade conforme o tipo: maior que zero para ENTRADA e diferente de zero para AJUSTE.
 * O erro é associado ao campo {@code quantity}.
 */
@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = MovementQuantityValidator.class)
public @interface ValidMovementQuantity {

    String message() default "quantidade inválida para o tipo de movimentação";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
