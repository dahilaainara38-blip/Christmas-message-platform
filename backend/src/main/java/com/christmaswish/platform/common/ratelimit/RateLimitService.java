package com.christmaswish.platform.common.ratelimit;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import org.springframework.stereotype.Service;

@Service
public class RateLimitService {

    private final RateLimitStore store;
    private final Clock clock;

    public RateLimitService(RateLimitStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public RateLimitDecision consume(
            String scope,
            String subject,
            long limit,
            Duration window) {
        Instant now = Instant.now(clock);
        long windowSeconds = Math.max(1, window.toSeconds());
        long bucket = now.getEpochSecond() / windowSeconds;
        Instant resetAt = Instant.ofEpochSecond((bucket + 1) * windowSeconds);
        String key = "rate:%s:%d:%s".formatted(
                scope,
                bucket,
                digest(subject));
        long count = store.increment(key, window);
        long remaining = Math.max(0, limit - count);
        long retryAfter = Math.max(1, Duration.between(now, resetAt).toSeconds());
        return new RateLimitDecision(count <= limit, limit, remaining, retryAfter, resetAt);
    }

    private String digest(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
