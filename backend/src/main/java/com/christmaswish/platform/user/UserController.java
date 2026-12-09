package com.christmaswish.platform.user;

import com.christmaswish.platform.auth.AppUser;
import com.christmaswish.platform.auth.AuthService;
import java.time.Instant;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final AuthService authService;

    public UserController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/me")
    public CurrentUser me(Authentication authentication) {
        AppUser user = authService.requireByEmail(authentication.getName());
        return new CurrentUser(
                user.getId(),
                user.getEmail(),
                user.getNickname(),
                user.getRole(),
                user.getCreatedAt());
    }

    public record CurrentUser(
            String id,
            String email,
            String nickname,
            String role,
            Instant createdAt) {
    }
}
