package com.christmaswish.platform.captcha;

import java.time.Duration;

public interface CaptchaStore {

    void putChallenge(String challengeId, String answer, Duration ttl);

    String consumeChallenge(String challengeId);

    void putToken(String token, Duration ttl);

    boolean consumeToken(String token);
}
