package com.christmaswish.platform.message;

import com.christmaswish.platform.common.id.IdGenerator;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "wall_decoration")
public class WallDecoration {

    @Id
    @Column(length = 26, nullable = false)
    private String id;

    @Column(name = "wall_id", nullable = false, length = 26)
    private String wallId;

    @Column(name = "message_id", nullable = false, unique = true, length = 26)
    private String messageId;

    @Column(name = "decoration_kind", nullable = false, length = 32)
    private String decorationKind;

    @Column(name = "visual_variant", nullable = false, length = 32)
    private String visualVariant;

    @Column(name = "slot_key", nullable = false, length = 64)
    private String slotKey;

    @Column(name = "cluster_key", length = 64)
    private String clusterKey;

    @Column(name = "z_index", nullable = false)
    private int zIndex;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected WallDecoration() {
    }

    public WallDecoration(
            String wallId,
            String messageId,
            String decorationKind,
            String visualVariant,
            String slotKey,
            int zIndex) {
        this.wallId = wallId;
        this.messageId = messageId;
        this.decorationKind = decorationKind;
        this.visualVariant = visualVariant;
        this.slotKey = slotKey;
        this.zIndex = zIndex;
        this.createdAt = Instant.now();
        this.updatedAt = createdAt;
    }

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = IdGenerator.newUlid();
        }
    }

    public String getMessageId() {
        return messageId;
    }

    public String getDecorationKind() {
        return decorationKind;
    }

    public String getVisualVariant() {
        return visualVariant;
    }

    public String getSlotKey() {
        return slotKey;
    }
}
