-- Script de inicialización completa de base de datos
-- Proyecto: Club de Tiro con Arco
-- Motor objetivo: MySQL 8+
--
-- Uso recomendado:
--   1. Crear la base de datos si no existe.
--   2. Seleccionar la base de datos.
--   3. Ejecutar este script completo una sola vez sobre una base vacía.

CREATE DATABASE IF NOT EXISTS archery_club
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE archery_club;

-- =========================================================
-- V1__initial_schema.sql
-- =========================================================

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

-- =========================================================
-- V2__enforce_member_registration_fields.sql
-- =========================================================

ALTER TABLE members
    MODIFY COLUMN phone VARCHAR(32) NOT NULL,
    MODIFY COLUMN birth_date DATE NOT NULL,
    MODIFY COLUMN license_number VARCHAR(64) NOT NULL,
    MODIFY COLUMN license_expiry_date DATE NOT NULL;

-- =========================================================
-- V3__limit_target_slot_uniqueness_to_active_reservations.sql
-- =========================================================

ALTER TABLE target_reservations
    DROP INDEX uk_target_reservations_target_slot,
    ADD COLUMN active_reservation_blocker TINYINT
        GENERATED ALWAYS AS (
            CASE
                WHEN status IN ('PENDING', 'APPROVED') THEN 1
                ELSE NULL
            END
        ) STORED,
    ADD UNIQUE INDEX uk_target_reservations_active_slot (
        target_id,
        reservation_date,
        time_slot,
        active_reservation_blocker
    );

-- =========================================================
-- V4__seed_application_admin.sql
-- =========================================================

INSERT INTO members (
    first_name,
    last_name,
    email,
    password_hash,
    phone,
    dni,
    birth_date,
    member_type,
    account_status,
    license_number,
    license_expiry_date,
    approved_at,
    created_at,
    updated_at
)
SELECT
    'Application',
    'Admin',
    'admin@clubarchery.es',
    '$2a$10$clzS7kwNHTJ/9xNLL8T6gO2v9ziylnsfgrShAcSbPN6NzptiZ1MF.',
    '+34000000000',
    'ADMIN-SEED',
    DATE '1990-01-01',
    'MONITOR',
    'ACTIVE',
    'LIC-ADMIN-SEED',
    DATE '2099-12-31',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1
    FROM members
    WHERE LOWER(email) = 'admin@clubarchery.es'
       OR UPPER(dni) = 'ADMIN-SEED'
);

INSERT INTO member_roles (member_id, role_id)
SELECT member.id, role.id
FROM members member
JOIN roles role ON role.code = 'ROLE_ADMIN'
WHERE LOWER(member.email) = 'admin@clubarchery.es'
  AND NOT EXISTS (
      SELECT 1
      FROM member_roles existing
      WHERE existing.member_id = member.id
        AND existing.role_id = role.id
  );

INSERT INTO member_roles (member_id, role_id)
SELECT member.id, role.id
FROM members member
JOIN roles role ON role.code = 'ROLE_MONITOR'
WHERE LOWER(member.email) = 'admin@clubarchery.es'
  AND NOT EXISTS (
      SELECT 1
      FROM member_roles existing
      WHERE existing.member_id = member.id
        AND existing.role_id = role.id
  );

-- =========================================================
-- V5__add_class_cancellation_fields.sql
-- =========================================================

ALTER TABLE class_sessions
    ADD COLUMN cancellation_reason TEXT NULL,
    ADD COLUMN cancelled_at TIMESTAMP NULL,
    ADD COLUMN cancelled_by_member_id BIGINT NULL,
    ADD CONSTRAINT fk_class_sessions_cancelled_by_member FOREIGN KEY (cancelled_by_member_id) REFERENCES members (id);

-- =========================================================
-- V6__create_fata_integration_tables.sql
-- =========================================================

CREATE TABLE fata_sources (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(64) NOT NULL,
    source_url VARCHAR(512) NOT NULL,
    active BIT NOT NULL DEFAULT b'1',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_fata_sources_code UNIQUE (code)
);

CREATE TABLE fata_sync_runs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    source_id BIGINT NOT NULL,
    status VARCHAR(32) NOT NULL,
    started_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    finished_at TIMESTAMP NULL,
    error_message TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_fata_sync_runs_source FOREIGN KEY (source_id) REFERENCES fata_sources (id),
    INDEX idx_fata_sync_runs_source_started_at (source_id, started_at)
);

CREATE TABLE fata_ranking_snapshots (
    id BIGINT NOT NULL AUTO_INCREMENT,
    source_id BIGINT NOT NULL,
    sync_run_id BIGINT NOT NULL,
    ranking_date DATE NULL,
    fetched_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    raw_payload LONGTEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_fata_ranking_snapshots_sync_run UNIQUE (sync_run_id),
    CONSTRAINT fk_fata_ranking_snapshots_source FOREIGN KEY (source_id) REFERENCES fata_sources (id),
    CONSTRAINT fk_fata_ranking_snapshots_sync_run FOREIGN KEY (sync_run_id) REFERENCES fata_sync_runs (id),
    INDEX idx_fata_ranking_snapshots_source_fetched_at (source_id, fetched_at)
);

CREATE TABLE fata_ranking_entries (
    id BIGINT NOT NULL AUTO_INCREMENT,
    snapshot_id BIGINT NOT NULL,
    ranking_position INT,
    athlete_name VARCHAR(150) NOT NULL,
    club_name VARCHAR(150),
    category VARCHAR(100),
    bow_type VARCHAR(100),
    competition_category VARCHAR(100),
    points DECIMAL(10, 2),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_fata_ranking_entries_snapshot FOREIGN KEY (snapshot_id) REFERENCES fata_ranking_snapshots (id),
    INDEX idx_fata_ranking_entries_snapshot_position (snapshot_id, ranking_position),
    INDEX idx_fata_ranking_entries_athlete_name (athlete_name)
);

-- =========================================================
-- V7__seed_fata_sources.sql
-- =========================================================

INSERT INTO fata_sources (code, source_url, active, created_at, updated_at)
SELECT
    'FATA_SALA_2025_2026',
    'https://resultados.fatarco.es/2026/raus.php',
    b'1',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1
    FROM fata_sources
    WHERE code = 'FATA_SALA_2025_2026'
);

INSERT INTO fata_sources (code, source_url, active, created_at, updated_at)
SELECT
    'FATA_AIRE_LIBRE_2026',
    'https://resultados.fatarco.es/2026/resultados.php?competicion=LANDAL26',
    b'1',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1
    FROM fata_sources
    WHERE code = 'FATA_AIRE_LIBRE_2026'
);

INSERT INTO fata_sources (code, source_url, active, created_at, updated_at)
SELECT
    'FATA_AIRE_LIBRE_2024_2025',
    'https://resultados.fatarco.es/2025/ranking.php',
    b'1',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1
    FROM fata_sources
    WHERE code = 'FATA_AIRE_LIBRE_2024_2025'
);

-- =========================================================
-- V8__add_admin_contact_change_verifications.sql
-- =========================================================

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

-- =========================================================
-- V9__expand_fata_sources_for_admin_management.sql
-- =========================================================

ALTER TABLE fata_sources
    ADD COLUMN name VARCHAR(150) NULL AFTER code,
    ADD COLUMN season_label VARCHAR(64) NULL AFTER name,
    ADD COLUMN competition_type VARCHAR(32) NULL AFTER season_label;

UPDATE fata_sources
SET name = 'Sala', season_label = '2025-2026', competition_type = 'SALA'
WHERE code = 'FATA_SALA_2025_2026';

UPDATE fata_sources
SET name = 'Aire libre', season_label = '2026', competition_type = 'AIRE_LIBRE'
WHERE code = 'FATA_AIRE_LIBRE_2026';

UPDATE fata_sources
SET name = 'Aire libre', season_label = '2024-2025', competition_type = 'AIRE_LIBRE'
WHERE code = 'FATA_AIRE_LIBRE_2024_2025';

ALTER TABLE fata_sources
    MODIFY COLUMN name VARCHAR(150) NOT NULL,
    MODIFY COLUMN season_label VARCHAR(64) NOT NULL,
    MODIFY COLUMN competition_type VARCHAR(32) NOT NULL;
