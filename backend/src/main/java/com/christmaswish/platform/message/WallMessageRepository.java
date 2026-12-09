package com.christmaswish.platform.message;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WallMessageRepository extends JpaRepository<WallMessage, String> {

    long countByWallIdAndModerationStatusAndDeletedAtIsNull(String wallId, String moderationStatus);

    List<WallMessage> findByWallIdAndModerationStatusAndDeletedAtIsNullOrderByCreatedAtAsc(
            String wallId,
            String moderationStatus);

    List<WallMessage> findByModerationStatusOrderByCreatedAtAsc(String moderationStatus);
}
