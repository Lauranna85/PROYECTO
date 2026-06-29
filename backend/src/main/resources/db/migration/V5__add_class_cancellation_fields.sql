ALTER TABLE class_sessions
    ADD COLUMN cancellation_reason TEXT NULL,
    ADD COLUMN cancelled_at TIMESTAMP NULL,
    ADD COLUMN cancelled_by_member_id BIGINT NULL,
    ADD CONSTRAINT fk_class_sessions_cancelled_by_member FOREIGN KEY (cancelled_by_member_id) REFERENCES members (id);
