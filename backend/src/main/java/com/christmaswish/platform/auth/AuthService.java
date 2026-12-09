package com.christmaswish.platform.auth;

import com.christmaswish.platform.common.api.ApiException;
import java.time.Instant;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(AppUserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public AppUser register(String email, String password, String nickname) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_IN_USE", "这个邮箱已经注册。");
        }
        return userRepository.save(new AppUser(
                normalizedEmail,
                passwordEncoder.encode(password),
                nickname.trim(),
                "USER"));
    }

    @Transactional
    public AppUser markLoggedIn(String email) {
        AppUser user = requireByEmail(email);
        user.setLastLoginAt(Instant.now());
        return user;
    }

    @Transactional(readOnly = true)
    public AppUser requireByEmail(String email) {
        return userRepository.findByEmailIgnoreCaseAndDeletedAtIsNull(email)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED,
                        "AUTHENTICATION_REQUIRED",
                        "请先登录。"));
    }

}
