package com.equipe404.rotaviva.core.needs.exception;

import com.equipe404.rotaviva.infra.exception.NotFoundException;

import java.util.UUID;

public class NeedNotFoundException extends NotFoundException {

    public NeedNotFoundException(UUID id) {
        super("Necessidade " + id + " não encontrada");
    }
}
