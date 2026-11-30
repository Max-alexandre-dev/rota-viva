package com.equipe404.rotaviva.infra.exception;

public abstract class UnauthorizedException extends BusinessException {

    protected UnauthorizedException(String message) {
        super(message);
    }
}
