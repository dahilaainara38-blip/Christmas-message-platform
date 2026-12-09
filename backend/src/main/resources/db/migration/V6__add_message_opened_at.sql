ALTER TABLE wall_message
    ADD COLUMN opened_at DATETIME(6) NULL AFTER moderation_reason_code;

