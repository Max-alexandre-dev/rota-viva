package com.equipe404.rotaviva.infra.security;

import java.time.Instant;

public record IssuedToken(String value, Instant issuedAt, Instant expiresAt) {
}
