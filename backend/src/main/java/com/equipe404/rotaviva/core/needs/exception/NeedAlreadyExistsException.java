package com.equipe404.rotaviva.core.needs.exception;

import com.equipe404.rotaviva.infra.exception.ConflictException;

import java.util.UUID;

public class NeedAlreadyExistsException extends ConflictException {

    public NeedAlreadyExistsException(UUID centerId, UUID resourceId) {
        super("Já existe necessidade do recurso " + resourceId + " no centro " + centerId);
    }
}
