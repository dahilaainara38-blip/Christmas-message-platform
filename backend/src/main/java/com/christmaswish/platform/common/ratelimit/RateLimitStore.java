package com.christmaswish.platform.common.ratelimit;

import java.time.Duration;

public interface RateLimitStore {

    long increment(String key, Duration window);
}
