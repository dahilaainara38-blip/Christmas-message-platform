package com.christmaswish.platform.festival;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FestivalRepository extends JpaRepository<Festival, String> {

    Optional<Festival> findByCodeAndEnabledTrue(String code);
}
