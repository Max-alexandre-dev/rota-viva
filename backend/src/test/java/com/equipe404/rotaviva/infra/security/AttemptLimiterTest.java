package com.equipe404.rotaviva.infra.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class AttemptLimiterTest {

    private final MutableClock clock = new MutableClock();
    private final AttemptLimiter limiter = new AttemptLimiter(3, Duration.ofMinutes(15), Duration.ofMinutes(10), clock);

    @Test
    void blocksAfterLimitAndUnlocksAfterLockout() {
        limiter.record("k");
        limiter.record("k");
        assertThat(limiter.blockedFor("k")).isEmpty();

        limiter.record("k");
        assertThat(limiter.blockedFor("k")).contains(Duration.ofMinutes(10));

        clock.advance(Duration.ofMinutes(9));
        assertThat(limiter.blockedFor("k")).contains(Duration.ofMinutes(1));

        clock.advance(Duration.ofMinutes(1));
        assertThat(limiter.blockedFor("k")).isEmpty();
        limiter.record("k");
        assertThat(limiter.blockedFor("k")).isEmpty();
    }

    @Test
    void attemptsOutsideTheWindowDoNotAccumulate() {
        limiter.record("k");
        limiter.record("k");
        clock.advance(Duration.ofMinutes(15));
        limiter.record("k");
        limiter.record("k");
        assertThat(limiter.blockedFor("k")).isEmpty();
    }

    @Test
    void keysAreIndependentAndResettable() {
        limiter.record("a");
        limiter.record("a");
        limiter.reset("a");
        limiter.record("a");
        limiter.record("b");
        limiter.record("b");
        limiter.record("b");
        assertThat(limiter.blockedFor("a")).isEmpty();
        assertThat(limiter.blockedFor("b")).isPresent();
    }

    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-01-01T00:00:00Z");

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
