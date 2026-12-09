package com.christmaswish.platform.report;

import com.christmaswish.platform.common.id.IdGenerator;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "content_report")
public class ContentReport {

    @Id
    @Column(length = 26, nullable = false)
    private String id;

    @Column(name = "wall_id", nullable = false, length = 26)
    private String wallId;

    @Column(name = "message_id", nullable = false, length = 26)
    private String messageId;

    @Column(name = "reporter_user_id", length = 26)
    private String reporterUserId;

    @Column(name = "reason_code", nullable = false, length = 64)
    private String reasonCode;

    @Column(length = 1000)
    private String detail;

    @Column(nullable = false, length = 24)
    private String status;

    @Column(name = "resolution_note", length = 1000)
    private String resolutionNote;

    @Column(name = "resolved_by_user_id", length = 26)
    private String resolvedByUserId;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ContentReport() {
    }

    public ContentReport(
            String wallId,
            String messageId,
            String reporterUserId,
            String reasonCode,
            String detail) {
        this.wallId = wallId;
        this.messageId = messageId;
        this.reporterUserId = reporterUserId;
        this.reasonCode = reasonCode;
        this.detail = detail;
        this.status = "OPEN";
        this.createdAt = Instant.now();
        this.updatedAt = createdAt;
    }

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = IdGenerator.newUlid();
        }
    }

    public void resolve(String note, String adminUserId, Instant now) {
        this.status = "RESOLVED";
        this.resolutionNote = note;
        this.resolvedByUserId = adminUserId;
        this.resolvedAt = now;
        this.updatedAt = now;
    }

    public String getId() {
        return id;
    }

    public String getWallId() {
        return wallId;
    }

    public String getMessageId() {
        return messageId;
    }

    public String getReasonCode() {
        return reasonCode;
    }

    public String getDetail() {
        return detail;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
