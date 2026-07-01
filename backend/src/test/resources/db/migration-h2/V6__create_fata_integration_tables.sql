CREATE TABLE fata_sources (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(64) NOT NULL,
    source_url VARCHAR(512) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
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
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_fata_sync_runs_source FOREIGN KEY (source_id) REFERENCES fata_sources (id)
);

CREATE INDEX idx_fata_sync_runs_source_started_at
    ON fata_sync_runs (source_id, started_at);

CREATE TABLE fata_ranking_snapshots (
    id BIGINT NOT NULL AUTO_INCREMENT,
    source_id BIGINT NOT NULL,
    sync_run_id BIGINT NOT NULL,
    ranking_date DATE NULL,
    fetched_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    raw_payload TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_fata_ranking_snapshots_sync_run UNIQUE (sync_run_id),
    CONSTRAINT fk_fata_ranking_snapshots_source FOREIGN KEY (source_id) REFERENCES fata_sources (id),
    CONSTRAINT fk_fata_ranking_snapshots_sync_run FOREIGN KEY (sync_run_id) REFERENCES fata_sync_runs (id)
);

CREATE INDEX idx_fata_ranking_snapshots_source_fetched_at
    ON fata_ranking_snapshots (source_id, fetched_at);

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
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_fata_ranking_entries_snapshot FOREIGN KEY (snapshot_id) REFERENCES fata_ranking_snapshots (id)
);

CREATE INDEX idx_fata_ranking_entries_snapshot_position
    ON fata_ranking_entries (snapshot_id, ranking_position);

CREATE INDEX idx_fata_ranking_entries_athlete_name
    ON fata_ranking_entries (athlete_name);
