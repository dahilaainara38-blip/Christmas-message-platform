package com.christmaswish.platform.wall;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageWallRepository extends JpaRepository<MessageWall, String> {

    Optional<MessageWall> findByShareCodeAndLifecycleStatusAndDeletedAtIsNull(
            String shareCode,
            String lifecycleStatus);

    Optional<MessageWall> findByIdAndDeletedAtIsNull(String id);

    List<MessageWall> findByOwnerUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(String ownerUserId);

    boolean existsByShareCode(String shareCode);
}
