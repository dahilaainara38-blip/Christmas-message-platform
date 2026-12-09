package com.christmaswish.platform.wall;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WallThemeRepository extends JpaRepository<WallTheme, String> {

    Optional<WallTheme> findByWallId(String wallId);
}
