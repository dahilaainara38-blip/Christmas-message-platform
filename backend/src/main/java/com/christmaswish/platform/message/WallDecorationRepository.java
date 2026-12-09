package com.christmaswish.platform.message;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WallDecorationRepository extends JpaRepository<WallDecoration, String> {

    long countByWallId(String wallId);

    Optional<WallDecoration> findByMessageId(String messageId);

    @Query("""
            select d
            from WallDecoration d
            join WallMessage m on m.id = d.messageId
            where d.wallId = :wallId
              and m.moderationStatus = 'APPROVED'
              and m.deletedAt is null
            order by d.slotKey asc
            """)
    List<WallDecoration> findVisibleByWallId(@Param("wallId") String wallId);
}
