package com.christmaswish.platform.captcha;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.stereotype.Service;

@Service
public class CaptchaService {

    private static final Duration CHALLENGE_TTL = Duration.ofMinutes(5);
    private static final Duration TOKEN_TTL = Duration.ofMinutes(5);

    private final CaptchaStore store;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public CaptchaService(CaptchaStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public CaptchaChallenge createChallenge() {
        int left = 2 + random.nextInt(8);
        int right = 2 + random.nextInt(8);
        String challengeId = randomValue(18);
        store.putChallenge(challengeId, Integer.toString(left + right), CHALLENGE_TTL);
        return new CaptchaChallenge(
                challengeId,
                "请计算 %d + %d".formatted(left, right),
                Instant.now(clock).plus(CHALLENGE_TTL));
    }

    public String verify(String challengeId, String answer) {
        String expected = store.consumeChallenge(challengeId);
        if (expected == null || answer == null || !expected.equals(answer.trim())) {
            return null;
        }
        String token = randomValue(32);
        store.putToken(tokenHash(token), TOKEN_TTL);
        return token;
    }

    public boolean consumeToken(String token) {
        return token != null
                && !token.isBlank()
                && store.consumeToken(tokenHash(token));
    }

    private String randomValue(int bytes) {
        byte[] value = new byte[bytes];
        random.nextBytes(value);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private String tokenHash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("Cannot hash captcha token", exception);
        }
    }
}
