package com.christmaswish.platform.theme;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ThemeTemplateRepository extends JpaRepository<ThemeTemplate, String> {

    Optional<ThemeTemplate> findFirstByTemplateKeyAndStatusOrderByTemplateVersionDesc(
            String templateKey,
            String status);
}
