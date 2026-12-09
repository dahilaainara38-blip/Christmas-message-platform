package com.christmaswish.platform.admin;

import com.christmaswish.platform.auth.AppUser;
import com.christmaswish.platform.auth.AppUserRepository;
import java.util.Arrays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminRoleBootstrap implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(AdminRoleBootstrap.class);

    private final AppUserRepository userRepository;
    private final String adminEmails;

    public AdminRoleBootstrap(
            AppUserRepository userRepository,
            @Value("${app.security.admin-emails:}") String adminEmails) {
        this.userRepository = userRepository;
        this.adminEmails = adminEmails;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Arrays.stream(adminEmails.split(","))
                .map(String::trim)
                .filter(email -> !email.isBlank())
                .forEach(email -> userRepository.findByEmailIgnoreCaseAndDeletedAtIsNull(email)
                        .ifPresentOrElse(
                                this::promote,
                                () -> LOGGER.warn(
                                        "Configured admin account does not exist yet: {}",
                                        email)));
    }

    private void promote(AppUser user) {
        if (!"ADMIN".equals(user.getRole())) {
            user.promoteToAdmin();
            userRepository.save(user);
            LOGGER.info("Promoted configured administrator: {}", user.getEmail());
        }
    }
}
