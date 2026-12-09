package com.christmaswish.platform.captcha;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("test")
public class InMemoryCaptchaStore implements CaptchaStore {

    private final ConcurrentHashMap<String, ExpiringValue> values =
            new ConcurrentHashMap<>();
    private final Clock clock;

    public InMemoryCaptchaStore(Clock clock) {
        this.clock = clock;
    }

    @Override
    public void putChallenge(String challengeId, String answer, Duration ttl) {
        values.put(challengeKey(challengeId), new ExpiringValue(answer, expiresAt(ttl)));
    }

    @Override
    public String consumeChallenge(String challengeId) {
        return consume(challengeKey(challengeId));
    }

    @Override
    public void putToken(String token, Duration ttl) {
        values.put(tokenKey(token), new ExpiringValue("1", expiresAt(ttl)));
    }

    @Override
    public boolean consumeToken(String token) {
        return "1".equals(consume(tokenKey(token)));
    }

    public void reset() {
        values.clear();
    }

    private String consume(String key) {
        ExpiringValue value = values.remove(key);
        if (value == null || !Instant.now(clock).isBefore(value.expiresAt())) {
            return null;
        }
        return value.value();
    }

    private Instant expiresAt(Duration ttl) {
        return Instant.now(clock).plus(ttl);
    }

    private String challengeKey(String challengeId) {
        return "challenge:" + challengeId;
    }

    private String tokenKey(String token) {
        return "token:" + token;
    }

    private record ExpiringValue(String value, Instant expiresAt) {
    }
}
