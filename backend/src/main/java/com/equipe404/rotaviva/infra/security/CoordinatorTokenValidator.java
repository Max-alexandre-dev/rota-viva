package com.equipe404.rotaviva.infra.security;

import com.equipe404.rotaviva.core.coordinators.service.CoordinatorService;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
public class CoordinatorTokenValidator implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2Error INVALID_SUBJECT =
            new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, "Token sem coordenador válido", null);

    private final CoordinatorService coordinators;

    public CoordinatorTokenValidator(CoordinatorService coordinators) {
        this.coordinators = coordinators;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        Long coordinatorId = parse(token.getSubject());
        if (coordinatorId == null || !coordinators.canAuthenticate(coordinatorId)) {
            return OAuth2TokenValidatorResult.failure(INVALID_SUBJECT);
        }
        return OAuth2TokenValidatorResult.success();
    }

    private static Long parse(String subject) {
        if (subject == null) {
            return null;
        }
        try {
            return Long.valueOf(subject);
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
