package com.equipe404.rotaviva.infra.security;

import com.equipe404.rotaviva.infra.exception.TooManyRequestsException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;

/** Limita erros de login (por e-mail e por IP) e cadastros (por IP). */
@Component
@EnableConfigurationProperties(AuthLimitProperties.class)
public class AuthAttemptGuard {

    private final AttemptLimiter loginByEmail;
    private final AttemptLimiter loginByIp;
    private final AttemptLimiter registrationByIp;

    @Autowired
    public AuthAttemptGuard(AuthLimitProperties properties) {
        this(properties, Clock.systemUTC());
    }

    AuthAttemptGuard(AuthLimitProperties properties, Clock clock) {
        AuthLimitProperties.Login login = properties.login();
        AuthLimitProperties.Registration registration = properties.registration();
        this.loginByEmail = new AttemptLimiter(login.maxFailuresPerEmail(), login.window(), login.lockout(), clock);
        this.loginByIp = new AttemptLimiter(login.maxFailuresPerIp(), login.window(), login.lockout(), clock);
        this.registrationByIp = new AttemptLimiter(registration.maxPerIp(), registration.window(),
                registration.window(), clock);
    }

    public void checkLogin(String email, String ip) {
        Optional<Duration> blocked = loginByEmail.blockedFor(emailKey(email)).or(() -> loginByIp.blockedFor(ip));
        if (blocked.isPresent()) {
            throw new TooManyRequestsException("Muitas tentativas de login sem sucesso. Tente novamente mais tarde.",
                    blocked.get());
        }
    }

    public void loginFailed(String email, String ip) {
        loginByEmail.record(emailKey(email));
        loginByIp.record(ip);
    }

    public void loginSucceeded(String email) {
        loginByEmail.reset(emailKey(email));
    }

    public void checkAndRecordRegistration(String ip) {
        registrationByIp.blockedFor(ip).ifPresent(remaining -> {
            throw new TooManyRequestsException("Muitos cadastros a partir desta origem. Tente novamente mais tarde.",
                    remaining);
        });
        registrationByIp.record(ip);
    }

    public void clear() {
        loginByEmail.clear();
        loginByIp.clear();
        registrationByIp.clear();
    }

    private static String emailKey(String email) {
        return email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
    }
}
