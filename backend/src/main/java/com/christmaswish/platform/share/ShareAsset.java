package com.christmaswish.platform.share;

import com.christmaswish.platform.common.id.IdGenerator;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "share_asset")
public class ShareAsset {

    @Id
    @Column(length = 26, nullable = false)
    private String id;

    @Column(name = "wall_id", nullable = false, length = 26)
    private String wallId;

    @Column(name = "asset_type", nullable = false, length = 24)
    private String assetType;

    @Column(name = "config_version", nullable = false)
    private long configVersion;

    @Column(nullable = false, length = 24)
    private String status;

    @Column(name = "object_key", length = 512)
    private String objectKey;

    @Column(name = "content_type", length = 120)
    private String contentType;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @Column(name = "generated_at")
    private Instant generatedAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ShareAsset() {
    }

    public ShareAsset(String wallId, String assetType, long configVersion) {
        this.wallId = wallId;
        this.assetType = assetType;
        this.configVersion = configVersion;
        this.status = "PENDING";
        this.createdAt = Instant.now();
        this.updatedAt = createdAt;
    }

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = IdGenerator.newUlid();
        }
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public void ready(String objectKey, String contentType) {
        this.status = "READY";
        this.objectKey = objectKey;
        this.contentType = contentType;
        this.generatedAt = Instant.now();
        this.errorMessage = null;
    }

    public void failed(String message) {
        this.status = "FAILED";
        this.errorMessage = message;
    }

    public String getId() {
        return id;
    }

    public String getAssetType() {
        return assetType;
    }

    public String getObjectKey() {
        return objectKey;
    }

    public String getContentType() {
        return contentType;
    }

    public String getStatus() {
        return status;
    }
}

