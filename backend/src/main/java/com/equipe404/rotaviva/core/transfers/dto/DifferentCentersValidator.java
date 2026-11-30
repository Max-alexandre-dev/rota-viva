package com.equipe404.rotaviva.core.transfers.dto;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class DifferentCentersValidator implements ConstraintValidator<DifferentCenters, TransferCreateRequest> {

    @Override
    public boolean isValid(TransferCreateRequest request, ConstraintValidatorContext context) {
        if (request == null || request.originCenterId() == null || request.destinationCenterId() == null
                || !request.originCenterId().equals(request.destinationCenterId())) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode("destinationCenterId")
                .addConstraintViolation();
        return false;
    }
}
