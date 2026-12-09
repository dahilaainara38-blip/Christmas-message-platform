package com.christmaswish.platform.captcha;

import com.christmaswish.platform.common.api.ApiException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/captcha")
public class CaptchaController {

    private final CaptchaService captchaService;

    public CaptchaController(CaptchaService captchaService) {
        this.captchaService = captchaService;
    }

    @PostMapping("/challenge")
    public CaptchaChallenge challenge() {
        return captchaService.createChallenge();
    }

    @PostMapping("/verify")
    public CaptchaVerification verify(@Valid @RequestBody VerifyRequest request) {
        String token = captchaService.verify(request.challengeId(), request.answer());
        if (token == null) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "CAPTCHA_INVALID",
                    "验证没有通过，请重新获取题目。");
        }
        return new CaptchaVerification(
                token,
                Instant.now().plusSeconds(300));
    }

    public record VerifyRequest(
            @NotBlank String challengeId,
            @NotBlank String answer) {
    }

    public record CaptchaVerification(String token, Instant expiresAt) {
    }
}
