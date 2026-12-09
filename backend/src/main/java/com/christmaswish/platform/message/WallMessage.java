package com.christmaswish.platform.message;

import com.christmaswish.platform.common.id.IdGenerator;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "wall_message")
public class WallMessage {

    @Id
    @Column(length = 26, nullable = false)
    private String id;

    @Column(name = "wall_id", nullable = false, length = 26)
    private String wallId;

    @JdbcTypeCode(SqlTypes.LONG32VARBINARY)
    @Column(name = "content_ciphertext", nullable = false, columnDefinition = "MEDIUMBLOB")
    private byte[] contentCiphertext;

    @Column(name = "content_nonce", nullable = false)
    private byte[] contentNonce;

    @Column(name = "encryption_key_version", nullable = false)
    private short encryptionKeyVersion;

    @Column(name = "display_mode", nullable = false, length = 16)
    private String displayMode;

    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(name = "sender_name_ciphertext", length = 1024)
    private byte[] senderNameCiphertext;

    @Column(name = "sender_name_nonce")
    private byte[] senderNameNonce;

    @Column(name = "moderation_status", nullable = false, length = 24)
    private String moderationStatus;

    @Column(name = "moderation_reason_code", length = 64)
    private String moderationReasonCode;

    @Column(name = "opened_at")
    private Instant openedAt;

    @Column(name = "created_ip_hash", length = 64)
    private String createdIpHash;

    @Column(name = "created_user_agent_hash", length = 64)
    private String createdUserAgentHash;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "optimistic_version", nullable = false)
    private long optimisticVersion;

    protected WallMessage() {
    }

    public WallMessage(
            String wallId,
            byte[] contentCiphertext,
            byte[] contentNonce,
            String displayMode,
            byte[] senderNameCiphertext,
            byte[] senderNameNonce) {
        this.wallId = wallId;
        this.contentCiphertext = contentCiphertext;
        this.contentNonce = contentNonce;
        this.displayMode = displayMode;
        this.senderNameCiphertext = senderNameCiphertext;
        this.senderNameNonce = senderNameNonce;
        this.encryptionKeyVersion = 1;
        this.moderationStatus = "PENDING";
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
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

    public void approve() {
        moderationStatus = "APPROVED";
        moderationReasonCode = null;
    }

    public void quarantine(String reasonCode) {
        moderationStatus = "QUARANTINED";
        moderationReasonCode = reasonCode;
    }

    public void reject(String reasonCode) {
        moderationStatus = "REJECTED";
        moderationReasonCode = reasonCode;
    }

    public void hide() {
        moderationStatus = "HIDDEN";
        moderationReasonCode = "REPORTED";
    }

    public void markOpened(Instant now) {
        if (openedAt == null) {
            openedAt = now;
        }
    }

    public void softDelete(Instant now) {
        deletedAt = now;
    }

    public String getId() {
        return id;
    }

    public String getWallId() {
        return wallId;
    }

    public byte[] getContentCiphertext() {
        return contentCiphertext;
    }

    public byte[] getContentNonce() {
        return contentNonce;
    }

    public String getDisplayMode() {
        return displayMode;
    }

    public byte[] getSenderNameCiphertext() {
        return senderNameCiphertext;
    }

    public byte[] getSenderNameNonce() {
        return senderNameNonce;
    }

    public String getModerationStatus() {
        return moderationStatus;
    }

    public String getModerationReasonCode() {
        return moderationReasonCode;
    }

    public Instant getOpenedAt() {
        return openedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }
}
