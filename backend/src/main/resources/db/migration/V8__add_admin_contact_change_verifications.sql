CREATE TABLE admin_contact_change_verifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    member_id BIGINT NOT NULL,
    pending_email VARCHAR(150) NOT NULL,
    pending_phone VARCHAR(32) NOT NULL,
    verification_code_hash VARCHAR(255) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    consumed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_admin_contact_change_verifications_member FOREIGN KEY (member_id) REFERENCES members (id),
    INDEX idx_admin_contact_change_verifications_member_state (member_id, consumed_at, created_at)
);
