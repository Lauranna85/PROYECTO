package com.club.archery.fata.parser;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ResultadosFataParserTest {

    private final ResultadosFataParser parser = new ResultadosFataParser();

    @Test
    void shouldParseOverviewFixtureIntoGroupsWithCompetitionUrls() throws IOException {
        String html = readFixture("resultados-landal26-index.html");

        FataParsedDocument document = parser.parseOverview(html, URI.create("https://resultados.fatarco.es/2026/resultados.php?competicion=LANDAL26"));

        assertThat(document.title()).isEqualTo("Liga Andaluza de Aire Libre 2026");
        assertThat(document.groups()).hasSize(2);
        assertThat(document.groups().getFirst().category()).isEqualTo("COMPUESTO ABSOLUTO HOMBRES");
        assertThat(document.groups().getFirst().rankingUrl())
                .isEqualTo("https://resultados.fatarco.es/2026/resultados.php?competicion=LANDAL26&categoria=COMPUESTO+ABSOLUTO+HOMBRES");
        assertThat(document.groups().getFirst().entries())
                .extracting(FataParsedEntry::athleteName)
                .containsExactly("RAPHAEL AMAR MATEJKA", "ALVARO DE LOS SANTOS SANCHEZ", "JUAN NAVARRETE MUÑOZ");
    }

    @Test
    void shouldParseCategoryFixtureIntoRankingEntries() throws IOException {
        String html = readFixture("resultados-landal26-category-compuesto-absoluto-hombres.html");

        FataParsedGroup group = parser.parseRankingGroup(
                html,
                URI.create("https://resultados.fatarco.es/2026/resultados.php?competicion=LANDAL26&categoria=COMPUESTO+ABSOLUTO+HOMBRES")
        );

        assertThat(group.category()).isEqualTo("COMPUESTO ABSOLUTO HOMBRES");
        assertThat(group.bowType()).isEqualTo("COMPUESTO");
        assertThat(group.competitionCategory()).isEqualTo("ABSOLUTO HOMBRES");
        assertThat(group.entries()).hasSize(2);
        assertThat(group.entries().getFirst().rankingPosition()).isEqualTo(1);
        assertThat(group.entries().getFirst().athleteName()).isEqualTo("RAPHAEL AMAR MATEJKA");
        assertThat(group.entries().getFirst().clubName()).isEqualTo("CLUB ASIRIO DE TIRO CON ARCO");
        assertThat(group.entries().getFirst().points()).isEqualByComparingTo(new BigDecimal("66"));
        assertThat(group.entries().getFirst().detailUrl())
                .isEqualTo("https://resultados.fatarco.es/2026/resultados.php?competicion=LANDAL26&detalles=531");
    }

    @Test
    void shouldParseDetailFixtureIntoClubName() throws IOException {
        String html = readFixture("resultados-landal26-detail-531.html");

        FataParsedEntry athlete = parser.parseAthleteDetail(
                html,
                URI.create("https://resultados.fatarco.es/2026/resultados.php?competicion=LANDAL26&detalles=531")
        );

        assertThat(athlete.athleteName()).isEqualTo("RAPHAEL AMAR MATEJKA");
        assertThat(athlete.clubName()).isEqualTo("CLUB ASIRIO DE TIRO CON ARCO");
    }

    @Test
    void shouldParseRankingPhpOverviewFixtureIntoGroupsWithCompetitionUrls() throws IOException {
        String html = readFixture("ranking-2025-index.html");

        FataParsedDocument document = parser.parseOverview(html, URI.create("https://resultados.fatarco.es/2025/ranking.php"));

        assertThat(document.title()).isEqualTo("Liga Andaluza de Aire Libre");
        assertThat(document.groups()).hasSize(2);
        assertThat(document.groups().getFirst().category()).isEqualTo("CM");
        assertThat(document.groups().getFirst().rankingUrl())
                .isEqualTo("https://resultados.fatarco.es/2025/ranking.php?categoria=CM");
        assertThat(document.groups().getFirst().entries())
                .extracting(FataParsedEntry::athleteName)
                .containsExactly("ALVARO DE LOS SANTOS SANCHEZ", "MARTIN REBOLLO GARRIDO", "JUAN NAVARRETE MUÑOZ");
    }

    @Test
    void shouldParseRankingPhpCategoryFixtureIntoRankingEntries() throws IOException {
        String html = readFixture("ranking-2025-category-cm.html");

        FataParsedGroup group = parser.parseRankingGroup(
                html,
                URI.create("https://resultados.fatarco.es/2025/ranking.php?categoria=CM")
        );

        assertThat(group.category()).isEqualTo("CM");
        assertThat(group.bowType()).isEqualTo("COMPUESTO");
        assertThat(group.competitionCategory()).isEqualTo("CM");
        assertThat(group.entries()).hasSize(2);
        assertThat(group.entries().getFirst().rankingPosition()).isEqualTo(1);
        assertThat(group.entries().getFirst().athleteName()).isEqualTo("ALVARO DE LOS SANTOS SANCHEZ");
        assertThat(group.entries().getFirst().clubName()).isEqualTo("CLUB ASIRIO DE TIRO CON ARCO");
        assertThat(group.entries().getFirst().points()).isEqualByComparingTo(new BigDecimal("75"));
        assertThat(group.entries().getFirst().detailUrl())
                .isEqualTo("https://resultados.fatarco.es/2025/ranking.php?detalles=1743");
    }

    @Test
    void shouldIgnoreRankingPhpCategoryNoiseOutsidePrimaryContent() throws IOException {
        String html = readFixture("ranking-2025-category-cm-with-noise.html");

        FataParsedGroup group = parser.parseRankingGroup(
                html,
                URI.create("https://resultados.fatarco.es/2025/ranking.php?categoria=CM")
        );

        assertThat(group.category()).isEqualTo("CM");
        assertThat(group.entries()).hasSize(2);
        assertThat(group.entries().getFirst().rankingPosition()).isEqualTo(1);
        assertThat(group.entries().getFirst().athleteName()).isEqualTo("ALVARO DE LOS SANTOS SANCHEZ");
    }

    @Test
    void shouldParseRankingPhpDetailFixtureIntoClubName() throws IOException {
        String html = readFixture("ranking-2025-detail-1743.html");

        FataParsedEntry athlete = parser.parseAthleteDetail(
                html,
                URI.create("https://resultados.fatarco.es/2025/ranking.php?detalles=1743")
        );

        assertThat(athlete.athleteName()).isEqualTo("ALVARO DE LOS SANTOS SANCHEZ");
        assertThat(athlete.clubName()).isEqualTo("CLUB ASIRIO DE TIRO CON ARCO");
    }

    @Test
    void shouldIgnoreRankingPhpDetailNoiseOutsidePrimaryContent() throws IOException {
        String html = readFixture("ranking-2025-detail-1743-with-noise.html");

        FataParsedEntry athlete = parser.parseAthleteDetail(
                html,
                URI.create("https://resultados.fatarco.es/2025/ranking.php?detalles=1743")
        );

        assertThat(athlete.athleteName()).isEqualTo("ALVARO DE LOS SANTOS SANCHEZ");
        assertThat(athlete.clubName()).isEqualTo("CLUB ASIRIO DE TIRO CON ARCO");
    }

    private String readFixture(String name) throws IOException {
        return Files.readString(Path.of("src", "test", "resources", "fixtures", "fata", name));
    }
}
