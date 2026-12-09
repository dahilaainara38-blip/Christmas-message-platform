package com.christmaswish.platform.wall;

import com.christmaswish.platform.common.id.IdGenerator;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "message_wall")
public class MessageWall {

    @Id
    @Column(length = 26, nullable = false)
    private String id;

    @Column(name = "owner_user_id", nullable = false, length = 26)
    private String ownerUserId;

    @Column(name = "festival_id", nullable = false, length = 26)
    private String festivalId;

    @Column(name = "theme_template_id", nullable = false, length = 26)
    private String themeTemplateId;

    @Column(name = "share_code", nullable = false, unique = true, length = 16)
    private String shareCode;

    @Column(nullable = false, length = 60)
    private String title;

    @Column(name = "recipient_name", length = 40)
    private String recipientName;

    @Column(length = 160)
    private String intro;

    @Column(name = "unlock_at", nullable = false)
    private Instant unlockAt;

    @Column(name = "lifecycle_status", nullable = false, length = 24)
    private String lifecycleStatus;

    @Column(name = "accepting_messages", nullable = false)
    private boolean acceptingMessages;

    @Column(name = "max_messages", nullable = false)
    private int maxMessages;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "archived_at")
    private Instant archivedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "optimistic_version", nullable = false)
    private long optimisticVersion;

    protected MessageWall() {
    }

    public MessageWall(
            String ownerUserId,
            String festivalId,
            String themeTemplateId,
            String shareCode,
            String title,
            String recipientName,
            String intro,
            Instant unlockAt) {
        this.ownerUserId = ownerUserId;
        this.festivalId = festivalId;
        this.themeTemplateId = themeTemplateId;
        this.shareCode = shareCode;
        this.title = title;
        this.recipientName = recipientName;
        this.intro = intro;
        this.unlockAt = unlockAt;
        this.lifecycleStatus = "DRAFT";
        this.acceptingMessages = true;
        this.maxMessages = 200;
    }

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = IdGenerator.newUlid();
        }
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public void publish() {
        lifecycleStatus = "PUBLISHED";
        publishedAt = Instant.now();
    }

    public void updateDetails(String title, String recipientName, String intro) {
        this.title = title;
        this.recipientName = recipientName;
        this.intro = intro;
    }

    public void changeUnlockAt(Instant unlockAt) {
        this.unlockAt = unlockAt;
    }

    public void setAcceptingMessages(boolean acceptingMessages) {
        this.acceptingMessages = acceptingMessages;
    }

    public void markConfigurationChanged() {
        updatedAt = Instant.now();
    }

    public boolean isLocked(Instant now) {
        return now.isBefore(unlockAt);
    }

    public String getId() {
        return id;
    }

    public String getOwnerUserId() {
        return ownerUserId;
    }

    public String getFestivalId() {
        return festivalId;
    }

    public String getThemeTemplateId() {
        return themeTemplateId;
    }

    public String getShareCode() {
        return shareCode;
    }

    public String getTitle() {
        return title;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public String getIntro() {
        return intro;
    }

    public Instant getUnlockAt() {
        return unlockAt;
    }

    public String getLifecycleStatus() {
        return lifecycleStatus;
    }

    public boolean isAcceptingMessages() {
        return acceptingMessages;
    }

    public int getMaxMessages() {
        return maxMessages;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
