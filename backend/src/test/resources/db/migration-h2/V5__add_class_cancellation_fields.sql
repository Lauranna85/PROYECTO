ALTER TABLE class_sessions ADD COLUMN cancellation_reason TEXT NULL;
ALTER TABLE class_sessions ADD COLUMN cancelled_at TIMESTAMP NULL;
ALTER TABLE class_sessions ADD COLUMN cancelled_by_member_id BIGINT NULL;
ALTER TABLE class_sessions ADD CONSTRAINT fk_class_sessions_cancelled_by_member FOREIGN KEY (cancelled_by_member_id) REFERENCES members (id);
