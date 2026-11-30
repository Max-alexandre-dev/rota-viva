package com.equipe404.rotaviva.core.coordinators.exception;

import com.equipe404.rotaviva.infra.exception.UnauthorizedException;

public class InvalidCredentialsException extends UnauthorizedException {

    public InvalidCredentialsException() {
        super("E-mail ou senha inválidos");
    }
}
