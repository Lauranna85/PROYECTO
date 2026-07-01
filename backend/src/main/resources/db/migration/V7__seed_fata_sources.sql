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
