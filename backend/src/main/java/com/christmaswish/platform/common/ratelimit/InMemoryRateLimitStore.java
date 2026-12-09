package com.christmaswish.platform.common.ratelimit;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("test")
public class InMemoryRateLimitStore implements RateLimitStore {

    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final Clock clock;

    public InMemoryRateLimitStore(Clock clock) {
        this.clock = clock;
    }

    @Override
    public long increment(String key, Duration window) {
        Instant now = Instant.now(clock);
        Window value = windows.compute(key, (ignored, existing) -> {
            if (existing == null || !now.isBefore(existing.expiresAt())) {
                return new Window(1, now.plus(window));
            }
            return new Window(existing.count() + 1, existing.expiresAt());
        });
        return value.count();
    }

    public void reset() {
        windows.clear();
    }

    private record Window(long count, Instant expiresAt) {
    }
}
