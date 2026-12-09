package com.christmaswish.platform;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.christmaswish.platform.captcha.InMemoryCaptchaStore;
import com.christmaswish.platform.common.ratelimit.InMemoryRateLimitStore;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@ActiveProfiles("test")
@AutoConfigureMockMvc
@SpringBootTest
class RateLimitAndSecurityErrorTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private InMemoryRateLimitStore rateLimitStore;

    @Autowired
    private InMemoryCaptchaStore captchaStore;

    @BeforeEach
    void resetRateLimitStore() {
        rateLimitStore.reset();
        captchaStore.reset();
    }

    @Test
    void limitsRepeatedLoginAttemptsWithStructuredJson() throws Exception {
        for (int attempt = 0; attempt < 10; attempt++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .with(csrf())
                            .with(request -> {
                                request.setRemoteAddr("203.0.113.10");
                                return request;
                            })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "email": "missing@example.com",
                                      "password": "wrong-password"
                                    }
                                    """))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        }

        mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .with(request -> {
                            request.setRemoteAddr("203.0.113.10");
                            return request;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "missing@example.com",
                                  "password": "wrong-password"
                                }
                                """))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.code").value("CAPTCHA_REQUIRED"))
                .andExpect(jsonPath("$.details.challengeEndpoint").exists());
    }

    @Test
    void limitsMessageSubmissionPerWallAndClient() throws Exception {
        for (int attempt = 0; attempt < 5; attempt++) {
            mockMvc.perform(post("/api/v1/public/walls/missing-tree/messages")
                            .with(csrf())
                            .with(request -> {
                                request.setRemoteAddr("203.0.113.11");
                                return request;
                            })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "content": "愿你平安喜乐。",
                                      "senderName": null,
                                      "displayMode": "ANONYMOUS"
                                    }
                                    """))
                    .andExpect(status().isNotFound());
        }

        mockMvc.perform(post("/api/v1/public/walls/missing-tree/messages")
                        .with(csrf())
                        .with(request -> {
                            request.setRemoteAddr("203.0.113.11");
                            return request;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "content": "愿你平安喜乐。",
                                  "senderName": null,
                                  "displayMode": "ANONYMOUS"
                                }
                                """))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("CAPTCHA_REQUIRED"));
    }

    @Test
    void verifiedCaptchaAllowsOneRetryPastTheRateLimit() throws Exception {
        for (int attempt = 0; attempt < 10; attempt++) {
            invalidLogin("203.0.113.12", null);
        }
        mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .with(request -> {
                            request.setRemoteAddr("203.0.113.12");
                            return request;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "missing@example.com",
                                  "password": "wrong-password"
                                }
                                """))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("CAPTCHA_REQUIRED"));

        MvcResult challenge = mockMvc.perform(post("/api/v1/public/captcha/challenge")
                        .with(csrf())
                        .with(request -> {
                            request.setRemoteAddr("203.0.113.12");
                            return request;
                        }))
                .andExpect(status().isOk())
                .andReturn();
        String challengeId = JsonPath.read(
                challenge.getResponse().getContentAsString(),
                "$.challengeId");
        String prompt = JsonPath.read(challenge.getResponse().getContentAsString(), "$.prompt");
        var matcher = java.util.regex.Pattern.compile("(\\d+) \\+ (\\d+)").matcher(prompt);
        if (!matcher.find()) {
            throw new AssertionError("unexpected captcha prompt: " + prompt);
        }
        int answer = Integer.parseInt(matcher.group(1)) + Integer.parseInt(matcher.group(2));

        MvcResult verification = mockMvc.perform(post("/api/v1/public/captcha/verify")
                        .with(csrf())
                        .with(request -> {
                            request.setRemoteAddr("203.0.113.12");
                            return request;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "challengeId": "%s",
                                  "answer": "%d"
                                }
                                """.formatted(challengeId, answer)))
                .andExpect(status().isOk())
                .andReturn();
        String token = JsonPath.read(
                verification.getResponse().getContentAsString(),
                "$.token");

        mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .with(request -> {
                            request.setRemoteAddr("203.0.113.12");
                            return request;
                        })
                        .header("X-Captcha-Token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "missing@example.com",
                                  "password": "wrong-password"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void returnsStructuredErrorsForAuthenticationAndCsrfFailures() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));

        mockMvc.perform(post("/api/v1/auth/logout"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_INVALID"));
    }

    private void invalidLogin(String remoteAddress, String captchaToken) throws Exception {
        var request = post("/api/v1/auth/login")
                .with(csrf())
                .with(mockRequest -> {
                    mockRequest.setRemoteAddr(remoteAddress);
                    return mockRequest;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "missing@example.com",
                          "password": "wrong-password"
                        }
                        """);
        if (captchaToken != null) {
            request.header("X-Captcha-Token", captchaToken);
        }
        mockMvc.perform(request)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }
}
