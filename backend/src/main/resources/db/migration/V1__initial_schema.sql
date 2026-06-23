CREATE TABLE roles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(64) NOT NULL,
    description VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_roles_code UNIQUE (code)
);

CREATE TABLE members (
    id BIGINT NOT NULL AUTO_INCREMENT,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(32),
    dni VARCHAR(32) NOT NULL,
    birth_date DATE,
    member_type VARCHAR(32) NOT NULL,
    account_status VARCHAR(32) NOT NULL,
    license_number VARCHAR(64),
    license_expiry_date DATE,
    bow_type VARCHAR(32),
    bow_category VARCHAR(32),
    competition_category VARCHAR(32),
    approved_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_members_email UNIQUE (email),
    CONSTRAINT uk_members_dni UNIQUE (dni)
);

CREATE TABLE member_roles (
    member_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (member_id, role_id),
    CONSTRAINT fk_member_roles_member FOREIGN KEY (member_id) REFERENCES members (id),
    CONSTRAINT fk_member_roles_role FOREIGN KEY (role_id) REFERENCES roles (id)
);

CREATE TABLE refresh_tokens (
    id BIGINT NOT NULL AUTO_INCREMENT,
    member_id BIGINT NOT NULL,
    token VARCHAR(255) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    revoked_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_refresh_tokens_token UNIQUE (token),
    CONSTRAINT fk_refresh_tokens_member FOREIGN KEY (member_id) REFERENCES members (id)
);

CREATE TABLE class_sessions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    class_date DATE NOT NULL,
    time_slot VARCHAR(32) NOT NULL,
    bow_type VARCHAR(32) NOT NULL,
    bow_category VARCHAR(32) NOT NULL,
    created_by_monitor_id BIGINT NOT NULL,
    notes TEXT,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_class_sessions_slot_monitor UNIQUE (class_date, time_slot, created_by_monitor_id),
    CONSTRAINT fk_class_sessions_monitor FOREIGN KEY (created_by_monitor_id) REFERENCES members (id)
);

CREATE TABLE class_enrollments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    class_session_id BIGINT NOT NULL,
    student_member_id BIGINT NOT NULL,
    status VARCHAR(32) NOT NULL,
    confirmed_by_monitor_id BIGINT NULL,
    confirmed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_class_enrollments_session_student UNIQUE (class_session_id, student_member_id),
    CONSTRAINT fk_class_enrollments_session FOREIGN KEY (class_session_id) REFERENCES class_sessions (id),
    CONSTRAINT fk_class_enrollments_student FOREIGN KEY (student_member_id) REFERENCES members (id),
    CONSTRAINT fk_class_enrollments_monitor FOREIGN KEY (confirmed_by_monitor_id) REFERENCES members (id)
);

CREATE TABLE targets (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(100) NOT NULL,
    active BIT NOT NULL DEFAULT b'1',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_targets_code UNIQUE (code)
);

CREATE TABLE target_reservations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    target_id BIGINT NOT NULL,
    member_id BIGINT NOT NULL,
    reservation_date DATE NOT NULL,
    time_slot VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    request_type VARCHAR(32) NOT NULL,
    approved_by_monitor_id BIGINT NULL,
    approved_at TIMESTAMP NULL,
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_target_reservations_target_slot UNIQUE (target_id, reservation_date, time_slot),
    CONSTRAINT fk_target_reservations_target FOREIGN KEY (target_id) REFERENCES targets (id),
    CONSTRAINT fk_target_reservations_member FOREIGN KEY (member_id) REFERENCES members (id),
    CONSTRAINT fk_target_reservations_monitor FOREIGN KEY (approved_by_monitor_id) REFERENCES members (id)
);

CREATE TABLE championships (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    modality VARCHAR(32) NOT NULL,
    environment_type VARCHAR(32) NOT NULL,
    location VARCHAR(150) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    source_type VARCHAR(32) NOT NULL,
    external_url VARCHAR(512),
    active BIT NOT NULL DEFAULT b'1',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE championship_participation_notices (
    id BIGINT NOT NULL AUTO_INCREMENT,
    member_id BIGINT NOT NULL,
    championship_id BIGINT NOT NULL,
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_championship_notices_member_championship UNIQUE (member_id, championship_id),
    CONSTRAINT fk_championship_notices_member FOREIGN KEY (member_id) REFERENCES members (id),
    CONSTRAINT fk_championship_notices_championship FOREIGN KEY (championship_id) REFERENCES championships (id)
);

CREATE TABLE championship_results (
    id BIGINT NOT NULL AUTO_INCREMENT,
    championship_id BIGINT NOT NULL,
    member_id BIGINT NOT NULL,
    ranking_position INT,
    score INT,
    won_championship BIT NOT NULL DEFAULT b'0',
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_championship_results_member_championship UNIQUE (championship_id, member_id),
    CONSTRAINT fk_championship_results_championship FOREIGN KEY (championship_id) REFERENCES championships (id),
    CONSTRAINT fk_championship_results_member FOREIGN KEY (member_id) REFERENCES members (id)
);

INSERT INTO roles (code, description) VALUES
    ('ROLE_ADMIN', 'Global administration role'),
    ('ROLE_MONITOR', 'Operational coach role'),
    ('ROLE_STUDENT', 'Club student role');

INSERT INTO targets (code, name, active) VALUES
    ('TARGET-1', 'Target 1', b'1'),
    ('TARGET-2', 'Target 2', b'1'),
    ('TARGET-3', 'Target 3', b'1'),
    ('TARGET-4', 'Target 4', b'1');
