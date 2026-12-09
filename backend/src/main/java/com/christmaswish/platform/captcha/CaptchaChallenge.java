package com.christmaswish.platform.captcha;

import java.time.Instant;

public record CaptchaChallenge(
        String challengeId,
        String prompt,
        Instant expiresAt) {
}
