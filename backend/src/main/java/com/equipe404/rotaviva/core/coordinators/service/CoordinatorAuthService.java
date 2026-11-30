package com.equipe404.rotaviva.core.coordinators.service;

import com.equipe404.rotaviva.core.coordinators.dto.CoordinatorAuthResponse;
import com.equipe404.rotaviva.core.coordinators.dto.CoordinatorCreateRequest;
import com.equipe404.rotaviva.core.coordinators.dto.CoordinatorLoginRequest;
import com.equipe404.rotaviva.core.coordinators.dto.CoordinatorResponse;
import com.equipe404.rotaviva.core.coordinators.entity.Coordinator;
import com.equipe404.rotaviva.core.coordinators.exception.InvalidCredentialsException;
import com.equipe404.rotaviva.core.coordinators.mapper.CoordinatorMapper;
import com.equipe404.rotaviva.infra.security.AuthAttemptGuard;
import com.equipe404.rotaviva.infra.security.IssuedToken;
import com.equipe404.rotaviva.infra.security.JwtTokenIssuer;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

/** Cadastro e login de coordenadores; os dois fluxos devolvem o access token. */
@Service
public class CoordinatorAuthService {

    private final CoordinatorService coordinators;
    private final CoordinatorMapper mapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenIssuer tokenIssuer;
    private final AuthAttemptGuard attempts;
    private final String unknownUserHash;

    public CoordinatorAuthService(CoordinatorService coordinators, CoordinatorMapper mapper,
                                  PasswordEncoder passwordEncoder, JwtTokenIssuer tokenIssuer,
                                  AuthAttemptGuard attempts) {
        this.coordinators = coordinators;
        this.mapper = mapper;
        this.passwordEncoder = passwordEncoder;
        this.tokenIssuer = tokenIssuer;
        this.attempts = attempts;
        this.unknownUserHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    public CoordinatorAuthResponse register(CoordinatorCreateRequest request, String clientIp) {
        attempts.checkAndRecordRegistration(clientIp);
        return authenticated(coordinators.create(request));
    }

    public CoordinatorAuthResponse login(CoordinatorLoginRequest request, String clientIp) {
        attempts.checkLogin(request.email(), clientIp);
        Optional<Coordinator> found = coordinators.findByEmail(request.email());
        String hash = found.map(Coordinator::getPasswordHash).orElse(null);
        boolean matches = passwordEncoder.matches(request.password(), hash != null ? hash : unknownUserHash);
        if (hash == null || !matches) {
            attempts.loginFailed(request.email(), clientIp);
            throw new InvalidCredentialsException();
        }
        attempts.loginSucceeded(request.email());
        return authenticated(mapper.toResponse(found.get()));
    }

    private CoordinatorAuthResponse authenticated(CoordinatorResponse coordinator) {
        IssuedToken token = tokenIssuer.issue(coordinator.id());
        long expiresIn = Duration.between(token.issuedAt(), token.expiresAt()).toSeconds();
        return new CoordinatorAuthResponse(token.value(), "Bearer", expiresIn, token.expiresAt(), coordinator);
    }
}
