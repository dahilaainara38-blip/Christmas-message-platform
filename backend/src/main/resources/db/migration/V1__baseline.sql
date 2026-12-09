-- Christmas Wish core domain baseline.
-- All application timestamps are stored in UTC with microsecond precision.

CREATE TABLE app_user (
    id CHAR(26) NOT NULL,
    email VARCHAR(320) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    nickname VARCHAR(40) NOT NULL,
    avatar_object_key VARCHAR(512) NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    email_verified_at DATETIME(6) NULL,
    last_login_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    deleted_at DATETIME(6) NULL,
    optimistic_version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_app_user_email (email),
    KEY idx_app_user_status_created (status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE festival (
    id CHAR(26) NOT NULL,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(80) NOT NULL,
    description VARCHAR(500) NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_festival_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE theme_template (
    id CHAR(26) NOT NULL,
    festival_id CHAR(26) NOT NULL,
    template_key VARCHAR(64) NOT NULL,
    template_version INT NOT NULL,
    display_name VARCHAR(80) NOT NULL,
    renderer_key VARCHAR(80) NOT NULL,
    config_schema_version INT NOT NULL,
    capabilities JSON NOT NULL,
    default_config JSON NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    published_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_theme_template_version (template_key, template_version),
    KEY idx_theme_template_festival_status (festival_id, status),
    CONSTRAINT fk_theme_template_festival
        FOREIGN KEY (festival_id) REFERENCES festival (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE message_wall (
    id CHAR(26) NOT NULL,
    owner_user_id CHAR(26) NOT NULL,
    festival_id CHAR(26) NOT NULL,
    theme_template_id CHAR(26) NOT NULL,
    share_code VARCHAR(16) NOT NULL,
    title VARCHAR(60) NOT NULL,
    recipient_name VARCHAR(40) NULL,
    intro VARCHAR(160) NULL,
    unlock_at DATETIME(6) NOT NULL,
    lifecycle_status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    accepting_messages TINYINT(1) NOT NULL DEFAULT 1,
    max_messages INT NOT NULL DEFAULT 200,
    published_at DATETIME(6) NULL,
    archived_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    deleted_at DATETIME(6) NULL,
    optimistic_version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_message_wall_share_code (share_code),
    KEY idx_message_wall_owner_created (owner_user_id, created_at),
    KEY idx_message_wall_publication (lifecycle_status, unlock_at),
    CONSTRAINT fk_message_wall_owner
        FOREIGN KEY (owner_user_id) REFERENCES app_user (id),
    CONSTRAINT fk_message_wall_festival
        FOREIGN KEY (festival_id) REFERENCES festival (id),
    CONSTRAINT fk_message_wall_template
        FOREIGN KEY (theme_template_id) REFERENCES theme_template (id),
    CONSTRAINT chk_message_wall_capacity CHECK (max_messages BETWEEN 1 AND 200)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE wall_theme (
    wall_id CHAR(26) NOT NULL,
    schema_version INT NOT NULL,
    config JSON NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    optimistic_version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (wall_id),
    CONSTRAINT fk_wall_theme_wall
        FOREIGN KEY (wall_id) REFERENCES message_wall (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE wall_message (
    id CHAR(26) NOT NULL,
    wall_id CHAR(26) NOT NULL,
    content_ciphertext MEDIUMBLOB NOT NULL,
    content_nonce VARBINARY(32) NOT NULL,
    encryption_key_version SMALLINT NOT NULL DEFAULT 1,
    display_mode VARCHAR(16) NOT NULL DEFAULT 'ANONYMOUS',
    sender_name_ciphertext VARBINARY(1024) NULL,
    sender_name_nonce VARBINARY(32) NULL,
    moderation_status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    moderation_reason_code VARCHAR(64) NULL,
    created_ip_hash CHAR(64) NULL,
    created_user_agent_hash CHAR(64) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    deleted_at DATETIME(6) NULL,
    optimistic_version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_wall_message_wall_status_created (wall_id, moderation_status, created_at),
    KEY idx_wall_message_wall_deleted (wall_id, deleted_at),
    CONSTRAINT fk_wall_message_wall
        FOREIGN KEY (wall_id) REFERENCES message_wall (id),
    CONSTRAINT chk_wall_message_display_mode
        CHECK (display_mode IN ('NAMED', 'ANONYMOUS')),
    CONSTRAINT chk_wall_message_moderation_status
        CHECK (moderation_status IN ('PENDING', 'APPROVED', 'QUARANTINED', 'REJECTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE wall_decoration (
    id CHAR(26) NOT NULL,
    wall_id CHAR(26) NOT NULL,
    message_id CHAR(26) NOT NULL,
    decoration_kind VARCHAR(32) NOT NULL,
    visual_variant VARCHAR(32) NOT NULL,
    slot_key VARCHAR(64) NOT NULL,
    cluster_key VARCHAR(64) NULL,
    z_index INT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_wall_decoration_message (message_id),
    UNIQUE KEY uk_wall_decoration_slot (wall_id, slot_key),
    CONSTRAINT fk_wall_decoration_wall
        FOREIGN KEY (wall_id) REFERENCES message_wall (id),
    CONSTRAINT fk_wall_decoration_message
        FOREIGN KEY (message_id) REFERENCES wall_message (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE share_asset (
    id CHAR(26) NOT NULL,
    wall_id CHAR(26) NOT NULL,
    asset_type VARCHAR(24) NOT NULL,
    config_version BIGINT NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    object_key VARCHAR(512) NULL,
    content_type VARCHAR(120) NULL,
    error_message VARCHAR(500) NULL,
    generated_at DATETIME(6) NULL,
    expires_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_share_asset_revision (wall_id, asset_type, config_version),
    KEY idx_share_asset_status_created (status, created_at),
    CONSTRAINT fk_share_asset_wall
        FOREIGN KEY (wall_id) REFERENCES message_wall (id),
    CONSTRAINT chk_share_asset_type
        CHECK (asset_type IN ('QR_CODE', 'SHARE_POSTER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE content_report (
    id CHAR(26) NOT NULL,
    wall_id CHAR(26) NOT NULL,
    message_id CHAR(26) NOT NULL,
    reporter_user_id CHAR(26) NULL,
    reason_code VARCHAR(64) NOT NULL,
    detail VARCHAR(1000) NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'OPEN',
    resolution_note VARCHAR(1000) NULL,
    resolved_by_user_id CHAR(26) NULL,
    resolved_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_content_report_status_created (status, created_at),
    KEY idx_content_report_message (message_id),
    CONSTRAINT fk_content_report_wall
        FOREIGN KEY (wall_id) REFERENCES message_wall (id),
    CONSTRAINT fk_content_report_message
        FOREIGN KEY (message_id) REFERENCES wall_message (id),
    CONSTRAINT fk_content_report_reporter
        FOREIGN KEY (reporter_user_id) REFERENCES app_user (id),
    CONSTRAINT fk_content_report_resolver
        FOREIGN KEY (resolved_by_user_id) REFERENCES app_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE audit_log (
    id CHAR(26) NOT NULL,
    actor_user_id CHAR(26) NULL,
    actor_role VARCHAR(32) NULL,
    action VARCHAR(80) NOT NULL,
    resource_type VARCHAR(64) NOT NULL,
    resource_id VARCHAR(64) NOT NULL,
    request_id VARCHAR(64) NULL,
    metadata JSON NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_audit_log_resource (resource_type, resource_id, created_at),
    KEY idx_audit_log_actor (actor_user_id, created_at),
    CONSTRAINT fk_audit_log_actor
        FOREIGN KEY (actor_user_id) REFERENCES app_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE outbox_job (
    id CHAR(26) NOT NULL,
    job_type VARCHAR(64) NOT NULL,
    aggregate_type VARCHAR(64) NOT NULL,
    aggregate_id VARCHAR(64) NOT NULL,
    payload JSON NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    attempts INT NOT NULL DEFAULT 0,
    available_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    locked_at DATETIME(6) NULL,
    completed_at DATETIME(6) NULL,
    last_error VARCHAR(1000) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_outbox_job_dispatch (status, available_at, created_at),
    KEY idx_outbox_job_aggregate (aggregate_type, aggregate_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
