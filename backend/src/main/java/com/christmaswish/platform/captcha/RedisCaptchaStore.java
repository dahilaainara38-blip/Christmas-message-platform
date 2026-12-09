package com.christmaswish.platform.captcha;

import java.time.Duration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
public class RedisCaptchaStore implements CaptchaStore {

    private final StringRedisTemplate redisTemplate;

    public RedisCaptchaStore(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void putChallenge(String challengeId, String answer, Duration ttl) {
        redisTemplate.opsForValue().set(challengeKey(challengeId), answer, ttl);
    }

    @Override
    public String consumeChallenge(String challengeId) {
        return redisTemplate.opsForValue().getAndDelete(challengeKey(challengeId));
    }

    @Override
    public void putToken(String token, Duration ttl) {
        redisTemplate.opsForValue().set(tokenKey(token), "1", ttl);
    }

    @Override
    public boolean consumeToken(String token) {
        return "1".equals(redisTemplate.opsForValue().getAndDelete(tokenKey(token)));
    }

    private String challengeKey(String challengeId) {
        return "captcha:challenge:" + challengeId;
    }

    private String tokenKey(String token) {
        return "captcha:token:" + token;
    }
}
