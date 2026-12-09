ALTER TABLE wall_message
    DROP CHECK chk_wall_message_moderation_status;

ALTER TABLE wall_message
    ADD CONSTRAINT chk_wall_message_moderation_status
        CHECK (moderation_status IN (
            'PENDING',
            'APPROVED',
            'QUARANTINED',
            'HIDDEN',
            'REJECTED'
        ));
