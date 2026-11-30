package com.equipe404.rotaviva.infra.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Contador de tentativas em memória, por chave (e-mail, IP...).
 * Ao atingir {@code maxAttempts} dentro de {@code window}, a chave fica bloqueada por {@code lockout}.
 * O estado não é compartilhado entre instâncias e é perdido ao reiniciar a aplicação.
 */
public class AttemptLimiter {

    private static final int PURGE_THRESHOLD = 10_000;

    private final int maxAttempts;
    private final Duration window;
    private final Duration lockout;
    private final Clock clock;
    private final Map<String, Entry> entries = new ConcurrentHashMap<>();

    public AttemptLimiter(int maxAttempts, Duration window, Duration lockout, Clock clock) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts deve ser pelo menos 1");
        }
        this.maxAttempts = maxAttempts;
        this.window = window;
        this.lockout = lockout;
        this.clock = clock;
    }

    /** Tempo restante de bloqueio da chave, se estiver bloqueada. */
    public Optional<Duration> blockedFor(String key) {
        Entry entry = entries.get(key);
        Instant now = clock.instant();
        if (entry == null || entry.lockedUntil == null || !now.isBefore(entry.lockedUntil)) {
            return Optional.empty();
        }
        return Optional.of(Duration.between(now, entry.lockedUntil));
    }

    /** Registra uma tentativa; bloqueia a chave quando o limite é atingido. */
    public void record(String key) {
        Instant now = clock.instant();
        purgeIfLarge(now);
        entries.compute(key, (ignored, entry) -> {
            if (entry == null || entry.expired(now) || entry.lockoutEnded(now)) {
                entry = new Entry(now);
            }
            entry.count++;
            if (entry.count >= maxAttempts) {
                entry.lockedUntil = now.plus(lockout);
            }
            return entry;
        });
    }

    public void reset(String key) {
        entries.remove(key);
    }

    public void clear() {
        entries.clear();
    }

    private void purgeIfLarge(Instant now) {
        if (entries.size() > PURGE_THRESHOLD) {
            entries.values().removeIf(entry -> entry.expired(now));
        }
    }

    private final class Entry {
        private final Instant windowStart;
        private int count;
        private Instant lockedUntil;

        private Entry(Instant windowStart) {
            this.windowStart = windowStart;
        }

        private boolean lockoutEnded(Instant now) {
            return lockedUntil != null && !now.isBefore(lockedUntil);
        }

        private boolean expired(Instant now) {
            boolean locked = lockedUntil != null && now.isBefore(lockedUntil);
            return !locked && !now.isBefore(windowStart.plus(window));
        }
    }
}
