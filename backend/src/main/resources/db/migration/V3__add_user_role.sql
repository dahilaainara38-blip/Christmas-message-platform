ALTER TABLE app_user
    ADD COLUMN role VARCHAR(24) NOT NULL DEFAULT 'USER' AFTER status;

CREATE INDEX idx_app_user_role_status
    ON app_user (role, status);
