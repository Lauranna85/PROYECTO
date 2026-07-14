package com.club.archery.fata.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("integration")
class FataMigrationIntegrationTest {

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldCreateFataTablesAndSeedExpectedSourcesThroughFlyway() throws Exception {
        assertThat(loadFataTables())
                .containsExactlyInAnyOrder(
                        "fata_sources",
                        "fata_sync_runs",
                        "fata_ranking_snapshots",
                        "fata_ranking_entries"
                );

        assertThat(jdbcTemplate.query(
                """
                SELECT code, name, season_label, competition_type, source_url, active
                FROM fata_sources
                ORDER BY code
                """,
                (resultSet, rowNum) -> new SeededSource(
                        resultSet.getString("code"),
                        resultSet.getString("name"),
                        resultSet.getString("season_label"),
                        resultSet.getString("competition_type"),
                        resultSet.getString("source_url"),
                        resultSet.getBoolean("active")
                )
        )).containsExactly(
                new SeededSource("FATA_AIRE_LIBRE_2024_2025", "Aire libre", "2024-2025", "AIRE_LIBRE", "https://resultados.fatarco.es/2025/ranking.php", true),
                new SeededSource("FATA_AIRE_LIBRE_2026", "Aire libre", "2026", "AIRE_LIBRE", "https://resultados.fatarco.es/2026/resultados.php?competicion=LANDAL26", true),
                new SeededSource("FATA_SALA_2025_2026", "Sala", "2025-2026", "SALA", "https://resultados.fatarco.es/2026/raus.php", true)
        );
    }

    private List<String> loadFataTables() throws Exception {
        try (Connection connection = dataSource.getConnection();
             var resultSet = connection.getMetaData().getTables(null, null, null, new String[] {"TABLE"})) {
            List<String> tableNames = new ArrayList<>();
            while (resultSet.next()) {
                String tableName = resultSet.getString("TABLE_NAME");
                if (tableName != null && tableName.toLowerCase().startsWith("fata_")) {
                    tableNames.add(tableName.toLowerCase());
                }
            }
            tableNames.sort(Comparator.naturalOrder());
            return tableNames;
        }
    }

    private record SeededSource(String code, String name, String seasonLabel, String competitionType, String sourceUrl, boolean active) {
    }
}
