package com.christmaswish.platform.common.ratelimit;

import java.time.Instant;

public record RateLimitDecision(
        boolean allowed,
        long limit,
        long remaining,
        long retryAfterSeconds,
        Instant resetAt) {
}
