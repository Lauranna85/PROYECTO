ALTER TABLE fata_sources ADD COLUMN name VARCHAR(150);
ALTER TABLE fata_sources ADD COLUMN season_label VARCHAR(64);
ALTER TABLE fata_sources ADD COLUMN competition_type VARCHAR(32);

UPDATE fata_sources
SET name = 'Sala', season_label = '2025-2026', competition_type = 'SALA'
WHERE code = 'FATA_SALA_2025_2026';

UPDATE fata_sources
SET name = 'Aire libre', season_label = '2026', competition_type = 'AIRE_LIBRE'
WHERE code = 'FATA_AIRE_LIBRE_2026';

UPDATE fata_sources
SET name = 'Aire libre', season_label = '2024-2025', competition_type = 'AIRE_LIBRE'
WHERE code = 'FATA_AIRE_LIBRE_2024_2025';

ALTER TABLE fata_sources ALTER COLUMN name VARCHAR(150) NOT NULL;
ALTER TABLE fata_sources ALTER COLUMN season_label VARCHAR(64) NOT NULL;
ALTER TABLE fata_sources ALTER COLUMN competition_type VARCHAR(32) NOT NULL;
