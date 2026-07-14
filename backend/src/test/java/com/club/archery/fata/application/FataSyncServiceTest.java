package com.club.archery.fata.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.club.archery.fata.api.dto.FataSyncResponse;
import com.club.archery.fata.client.FataHttpClient;
import com.club.archery.fata.domain.FataCompetitionType;
import com.club.archery.fata.domain.FataSource;
import com.club.archery.fata.infrastructure.FataRankingEntryRepository;
import com.club.archery.fata.infrastructure.FataRankingSnapshotRepository;
import com.club.archery.fata.infrastructure.FataSourceRepository;
import com.club.archery.fata.infrastructure.FataSyncRunRepository;
import com.club.archery.fata.parser.FataParsedDocument;
import com.club.archery.fata.parser.FataParsedEntry;
import com.club.archery.fata.parser.FataParsedGroup;
import com.club.archery.fata.parser.FataParser;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("integration")
@Import({FataSyncService.class, FataSyncServiceTest.FixedClockConfiguration.class})
class FataSyncServiceTest {

    @Autowired
    private FataSyncService fataSyncService;

    @Autowired
    private FataSourceRepository fataSourceRepository;

    @Autowired
    private FataSyncRunRepository fataSyncRunRepository;

    @Autowired
    private FataRankingSnapshotRepository fataRankingSnapshotRepository;

    @Autowired
    private FataRankingEntryRepository fataRankingEntryRepository;

    @MockBean
    private FataHttpClient fataHttpClient;

    @MockBean
    private FataParser fataParser;

    @Test
    void syncSourceShouldPersistSuccessfulRunSnapshotAndEntries() {
        when(fataParser.supports(eq("https://resultados.fatarco.es/2026/raus.php"))).thenReturn(true);
        when(fataHttpClient.fetch(any())).thenReturn("<html></html>");
        when(fataParser.parseOverview(any(), any())).thenReturn(new FataParsedDocument(
                "Liga Andaluza de Sala",
                List.of(new FataParsedGroup("CM", "COMPUESTO", "CM", "https://resultados.fatarco.es/2026/raus.php?categoria=CM", List.of()))
        ));
        when(fataParser.parseRankingGroup(any(), any())).thenReturn(new FataParsedGroup(
                "CM",
                "COMPUESTO",
                "CM",
                "https://resultados.fatarco.es/2026/raus.php?categoria=CM",
                List.of(
                        new FataParsedEntry(1, "AGUSTIN RODRIGUEZ GUTIERREZ", "1091", new BigDecimal("1716"), "https://resultados.fatarco.es/2026/raus.php?detalles=4776"),
                        new FataParsedEntry(2, "JUAN NAVARRETE MUÑOZ", "2752", new BigDecimal("1714"), null)
                )
        ));
        when(fataParser.parseAthleteDetail(any(), any())).thenReturn(new FataParsedEntry(null, "AGUSTIN RODRIGUEZ GUTIERREZ", "CLUB ASIRIO DE TIRO CON ARCO", null, null));

        FataSyncResponse response = fataSyncService.syncSource("FATA_SALA_2025_2026");

        assertThat(response.status()).isEqualTo("SUCCEEDED");
        assertThat(response.entriesImported()).isEqualTo(2);
        var syncRun = fataSyncRunRepository.findById(response.syncRunId()).orElseThrow();
        assertThat(syncRun.getStatus().name()).isEqualTo("SUCCEEDED");
        assertThat(syncRun.getFinishedAt()).isEqualTo(java.time.LocalDateTime.of(2026, 7, 2, 12, 0));
        var snapshot = fataRankingSnapshotRepository.findById(response.snapshotId()).orElseThrow();
        assertThat(snapshot.getSource().getCode()).isEqualTo("FATA_SALA_2025_2026");
        assertThat(snapshot.getRawPayload()).isEqualTo("<html></html>");
        assertThat(fataRankingEntryRepository.findAllBySnapshot_IdOrderByRankingPositionAscIdAsc(response.snapshotId()))
                .hasSize(2)
                .extracting(entry -> entry.getAthleteName(), entry -> entry.getClubName(), entry -> entry.getPoints())
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("AGUSTIN RODRIGUEZ GUTIERREZ", "CLUB ASIRIO DE TIRO CON ARCO", new BigDecimal("1716")),
                        org.assertj.core.groups.Tuple.tuple("JUAN NAVARRETE MUÑOZ", "2752", new BigDecimal("1714"))
                );
        assertThat(fataSourceRepository.findByCode("FATA_SALA_2025_2026")).isPresent();
    }

    @Test
    void syncSourceShouldKeepLatestSnapshotVisibleWhenLaterSyncFails() {
        when(fataParser.supports(eq("https://resultados.fatarco.es/2026/raus.php"))).thenReturn(true);
        when(fataHttpClient.fetch(any())).thenReturn("<html></html>");
        when(fataParser.parseOverview(any(), any())).thenReturn(new FataParsedDocument(
                "Liga Andaluza de Sala",
                List.of(new FataParsedGroup("CM", "COMPUESTO", "CM", "https://resultados.fatarco.es/2026/raus.php?categoria=CM", List.of()))
        ));
        when(fataParser.parseRankingGroup(any(), any())).thenReturn(new FataParsedGroup(
                "CM",
                "COMPUESTO",
                "CM",
                "https://resultados.fatarco.es/2026/raus.php?categoria=CM",
                List.of(new FataParsedEntry(1, "AGUSTIN RODRIGUEZ GUTIERREZ", "CLUB ASIRIO", new BigDecimal("1716"), null))
        ));

        FataSyncResponse firstResponse = fataSyncService.syncSource("FATA_SALA_2025_2026");

        when(fataHttpClient.fetch(any())).thenThrow(new IllegalStateException("FATA site unavailable"));

        assertThatThrownBy(() -> fataSyncService.syncSource("FATA_SALA_2025_2026"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("FATA site unavailable");

        Long sourceId = fataSourceRepository.findByCode("FATA_SALA_2025_2026").orElseThrow().getId();
        var latestSnapshot = fataRankingSnapshotRepository.findTopBySource_IdOrderByFetchedAtDescIdDesc(sourceId).orElseThrow();
        var latestRun = fataSyncRunRepository.findTopBySource_IdOrderByStartedAtDescIdDesc(sourceId).orElseThrow();

        assertThat(latestSnapshot.getId()).isEqualTo(firstResponse.snapshotId());
        assertThat(latestRun.getStatus().name()).isEqualTo("FAILED");
        assertThat(latestRun.getErrorMessage()).isEqualTo("FATA site unavailable");
    }

    @Test
    void syncActiveSourcesShouldSkipInactiveOrUnsupportedSources() {
        FataSource inactiveSource = new FataSource();
        inactiveSource.setCode("FATA_TEST_INACTIVE");
        inactiveSource.setName("Test inactive");
        inactiveSource.setSeasonLabel("2026");
        inactiveSource.setCompetitionType(FataCompetitionType.SALA);
        inactiveSource.setSourceUrl("https://resultados.fatarco.es/test/inactive.php");
        inactiveSource.setActive(false);
        fataSourceRepository.saveAndFlush(inactiveSource);

        when(fataParser.supports(eq("https://resultados.fatarco.es/2026/raus.php"))).thenReturn(true);
        when(fataParser.supports(eq("https://resultados.fatarco.es/2025/ranking.php"))).thenReturn(false);
        when(fataParser.supports(eq("https://resultados.fatarco.es/2026/resultados.php?competicion=LANDAL26"))).thenReturn(false);
        when(fataHttpClient.fetch(any())).thenReturn("<html></html>");
        when(fataParser.parseOverview(any(), any())).thenReturn(new FataParsedDocument(
                "Liga Andaluza de Sala",
                List.of(new FataParsedGroup("CM", "COMPUESTO", "CM", "https://resultados.fatarco.es/2026/raus.php?categoria=CM", List.of()))
        ));
        when(fataParser.parseRankingGroup(any(), any())).thenReturn(new FataParsedGroup(
                "CM",
                "COMPUESTO",
                "CM",
                "https://resultados.fatarco.es/2026/raus.php?categoria=CM",
                List.of(new FataParsedEntry(1, "AGUSTIN RODRIGUEZ GUTIERREZ", "CLUB ASIRIO", new BigDecimal("1716"), null))
        ));

        List<FataSyncResponse> responses = fataSyncService.syncActiveSources();

        assertThat(responses)
                .hasSize(1)
                .extracting(FataSyncResponse::sourceCode)
                .containsExactly("FATA_SALA_2025_2026");
        assertThat(fataSyncRunRepository.findAll())
                .extracting(run -> run.getSource().getCode())
                .containsExactly("FATA_SALA_2025_2026");
    }

    @TestConfiguration
    static class FixedClockConfiguration {

        @Bean
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-07-02T12:00:00Z"), ZoneOffset.UTC);
        }
    }
}
