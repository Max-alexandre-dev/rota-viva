package com.equipe404.rotaviva.core.transfers.dto;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = DifferentCentersValidator.class)
public @interface DifferentCenters {

    String message() default "deve ser diferente do centro de origem";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
