package com.club.archery.fata.parser;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class RausFataParserTest {

    private final RausFataParser parser = new RausFataParser();

    @Test
    void shouldParseOverviewFixtureIntoGroupsWithRankingUrls() throws IOException {
        String html = readFixture("raus-index.html");

        FataParsedDocument document = parser.parseOverview(html, URI.create("https://resultados.fatarco.es/2026/raus.php"));

        assertThat(document.title()).isEqualTo("Liga Andaluza de Sala");
        assertThat(document.groups()).isNotEmpty();
        assertThat(document.groups().getFirst().category()).isEqualTo("COMPUESTO ABSOLUTO HOMBRE");
        assertThat(document.groups().getFirst().rankingUrl())
                .isEqualTo("https://resultados.fatarco.es/2026/raus.php?categoria=COMPUESTO%20ABSOLUTO%20HOMBRE");
        assertThat(document.groups().getFirst().entries())
                .extracting(FataParsedEntry::athleteName)
                .containsExactly("AGUSTIN RODRIGUEZ GUTIERREZ", "JUAN NAVARRETE MUÑOZ", "ANTONIO CUBERO HIERRO");
    }

    @Test
    void shouldParseCategoryFixtureIntoRankingEntries() throws IOException {
        String html = readFixture("raus-category-cm.html");

        FataParsedGroup group = parser.parseRankingGroup(html, URI.create("https://resultados.fatarco.es/2026/raus.php?categoria=CM"));

        assertThat(group.category()).isEqualTo("CM");
        assertThat(group.bowType()).isEqualTo("COMPUESTO");
        assertThat(group.entries()).hasSize(12);
        assertThat(group.entries().getFirst().rankingPosition()).isEqualTo(1);
        assertThat(group.entries().getFirst().athleteName()).isEqualTo("AGUSTIN RODRIGUEZ GUTIERREZ");
        assertThat(group.entries().getFirst().clubName()).isEqualTo("1091");
        assertThat(group.entries().getFirst().points()).isEqualByComparingTo(new BigDecimal("1716"));
        assertThat(group.entries().getFirst().detailUrl())
                .isEqualTo("https://resultados.fatarco.es/2026/raus.php?detalles=4776");
    }

    @Test
    void shouldParseDetailFixtureIntoClubName() throws IOException {
        String html = readFixture("raus-detail-4776.html");

        FataParsedEntry athlete = parser.parseAthleteDetail(html, URI.create("https://resultados.fatarco.es/2026/raus.php?detalles=4776"));

        assertThat(athlete.athleteName()).isEqualTo("AGUSTIN RODRIGUEZ GUTIERREZ");
        assertThat(athlete.clubName()).isEqualTo("CLUB ASIRIO DE TIRO CON ARCO");
    }

    private String readFixture(String name) throws IOException {
        return Files.readString(Path.of("src", "test", "resources", "fixtures", "fata", name));
    }
}
