package com.christmaswish.platform.common.ratelimit;

import com.christmaswish.platform.captcha.CaptchaService;
import com.christmaswish.platform.common.web.JsonErrorWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Logger LOGGER = LoggerFactory.getLogger(RateLimitFilter.class);
    private static final Pattern MESSAGE_PATH =
            Pattern.compile("^/api/v1/public/walls/([^/]+)/messages$");
    public static final String CAPTCHA_HEADER = "X-Captcha-Token";

    private final RateLimitService rateLimitService;
    private final JsonErrorWriter errorWriter;
    private final CaptchaService captchaService;

    public RateLimitFilter(
            RateLimitService rateLimitService,
            JsonErrorWriter errorWriter,
            CaptchaService captchaService) {
        this.rateLimitService = rateLimitService;
        this.errorWriter = errorWriter;
        this.captchaService = captchaService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            String path = request.getRequestURI();
            RateLimitDecision decision = switch (path) {
                case "/api/v1/auth/login" ->
                        consume("auth-login", client(request), 10, Duration.ofMinutes(15));
                case "/api/v1/auth/register" ->
                        consume("auth-register", client(request), 5, Duration.ofHours(1));
                case "/api/v1/public/captcha/challenge" ->
                        consume("captcha-challenge", client(request), 10, Duration.ofMinutes(1));
                case "/api/v1/public/captcha/verify" ->
                        consume("captcha-verify", client(request), 10, Duration.ofMinutes(1));
                default -> messageDecision(request, path);
            };

            if (decision == null) {
                filterChain.doFilter(request, response);
                return;
            }

            addHeaders(response, decision);
            if (!decision.allowed()) {
                response.setHeader("Retry-After", Long.toString(decision.retryAfterSeconds()));
                if (path.startsWith("/api/v1/public/captcha/")) {
                    errorWriter.write(
                            request,
                            response,
                            HttpStatus.TOO_MANY_REQUESTS.value(),
                            "RATE_LIMITED",
                            "验证码请求太频繁，请稍后再试。");
                    return;
                }
                String captchaToken = request.getHeader(CAPTCHA_HEADER);
                if (captchaService.consumeToken(captchaToken)) {
                    filterChain.doFilter(request, response);
                    return;
                }
                errorWriter.write(
                        request,
                        response,
                        HttpStatus.TOO_MANY_REQUESTS.value(),
                        captchaToken == null || captchaToken.isBlank()
                                ? "CAPTCHA_REQUIRED"
                                : "CAPTCHA_INVALID",
                        "请完成安全验证后继续。",
                        Map.of(
                                "challengeEndpoint",
                                "/api/v1/public/captcha/challenge",
                                "header",
                                CAPTCHA_HEADER));
                return;
            }
            filterChain.doFilter(request, response);
        } catch (RuntimeException exception) {
            LOGGER.error("Rate limit store failed closed", exception);
            errorWriter.write(
                    request,
                    response,
                    HttpStatus.SERVICE_UNAVAILABLE.value(),
                    "RATE_LIMIT_UNAVAILABLE",
                    "请求保护暂时不可用，请稍后再试。");
        }
    }

    private RateLimitDecision messageDecision(HttpServletRequest request, String path) {
        Matcher matcher = MESSAGE_PATH.matcher(path);
        if (!matcher.matches()) {
            return null;
        }
        String shareCode = matcher.group(1);
        String subject = client(request) + ":" + shareCode;
        RateLimitDecision minute = consume(
                "wall-message-minute",
                subject,
                5,
                Duration.ofMinutes(1));
        if (!minute.allowed()) {
            return minute;
        }
        return consume(
                "wall-message-day",
                subject,
                30,
                Duration.ofDays(1));
    }

    private RateLimitDecision consume(
            String scope,
            String subject,
            long limit,
            Duration window) {
        return rateLimitService.consume(scope, subject, limit, window);
    }

    private String client(HttpServletRequest request) {
        String remoteAddress = request.getRemoteAddr();
        return remoteAddress == null || remoteAddress.isBlank() ? "unknown" : remoteAddress;
    }

    private void addHeaders(HttpServletResponse response, RateLimitDecision decision) {
        response.setHeader("X-RateLimit-Limit", Long.toString(decision.limit()));
        response.setHeader("X-RateLimit-Remaining", Long.toString(decision.remaining()));
        response.setHeader("X-RateLimit-Reset", Long.toString(decision.resetAt().getEpochSecond()));
    }
}
