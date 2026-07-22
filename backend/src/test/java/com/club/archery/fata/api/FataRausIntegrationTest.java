package com.club.archery.fata.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.club.archery.fata.client.FataHttpClient;
import com.club.archery.fata.infrastructure.FataRankingEntryRepository;
import com.club.archery.fata.infrastructure.FataRankingSnapshotRepository;
import com.club.archery.fata.infrastructure.FataSourceRepository;
import com.club.archery.fata.infrastructure.FataSyncRunRepository;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.util.StreamUtils;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration")
class FataRausIntegrationTest {

    private static final String SOURCE_CODE = "FATA_SALA_2025_2026";
    private static final String SOURCE_URL = "https://resultados.fatarco.es/2026/raus.php";
    private static final String CATEGORY_URL = "https://resultados.fatarco.es/2026/raus.php?categoria=CM";
    private static final String DETAIL_URL = "https://resultados.fatarco.es/2026/raus.php?detalles=4776";

    @Autowired
    private MockMvc mockMvc;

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
    private Clock clock;

    @BeforeEach
    void cleanPersistedRankings() {
        when(clock.getZone()).thenReturn(ZoneOffset.UTC);
        when(clock.instant()).thenReturn(Instant.parse("2026-07-03T12:00:00Z"));
        fataRankingEntryRepository.deleteAll();
        fataRankingSnapshotRepository.deleteAll();
        fataSyncRunRepository.deleteAll();
    }

    @Test
    void syncAndLatestRankingShouldProveRausVerticalPathWithPersistedData() throws Exception {
        String overviewFixture = readFixture("fixtures/fata/raus-index-integration.html");
        String categoryFixture = readFixture("fixtures/fata/raus-category-cm-integration.html");
        String detailFixture = readFixture("fixtures/fata/raus-detail-4776.html");

        when(fataHttpClient.fetch(SOURCE_URL)).thenReturn(overviewFixture);
        when(fataHttpClient.fetch(CATEGORY_URL)).thenReturn(categoryFixture);
        when(fataHttpClient.fetch(DETAIL_URL)).thenReturn(detailFixture);

        mockMvc.perform(post("/api/v1/admin/fata/sync/{sourceCode}", SOURCE_CODE)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceCode").value(SOURCE_CODE))
                .andExpect(jsonPath("$.status").value("SUCCEEDED"))
                .andExpect(jsonPath("$.entriesImported").value(2));

        var source = fataSourceRepository.findByCode(SOURCE_CODE).orElseThrow();
        var syncRun = fataSyncRunRepository.findTopBySource_IdOrderByStartedAtDescIdDesc(source.getId()).orElseThrow();
        var snapshot = fataRankingSnapshotRepository.findTopBySource_IdOrderByFetchedAtDescIdDesc(source.getId()).orElseThrow();
        var entries = fataRankingEntryRepository.findAllBySnapshot_IdOrderByRankingPositionAscIdAsc(snapshot.getId());

        assertThat(syncRun.getStatus().name()).isEqualTo("SUCCEEDED");
        assertThat(syncRun.getFinishedAt()).isEqualTo(java.time.LocalDateTime.of(2026, 7, 3, 12, 0));
        assertThat(snapshot.getRawPayload()).isEqualTo(overviewFixture);
        assertThat(entries)
                .hasSize(2)
                .extracting(entry -> entry.getRankingPosition(), entry -> entry.getAthleteName(), entry -> entry.getClubName())
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(1, "AGUSTIN RODRIGUEZ GUTIERREZ", "CLUB ASIRIO DE TIRO CON ARCO"),
                        org.assertj.core.groups.Tuple.tuple(2, "JUAN NAVARRETE MUÑOZ", "2752")
                );
        assertThat(entries.get(0).getPoints()).isEqualByComparingTo(new BigDecimal("1716"));
        assertThat(entries.get(1).getPoints()).isEqualByComparingTo(new BigDecimal("1714"));

        mockMvc.perform(get("/api/v1/fata/rankings/{sourceCode}/latest", SOURCE_CODE)
                        .with(user("member").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceCode").value(SOURCE_CODE))
                .andExpect(jsonPath("$.totalEntries").value(2))
                .andExpect(jsonPath("$.groups.length()").value(1))
                .andExpect(jsonPath("$.groups[0].category").value("CM"))
                .andExpect(jsonPath("$.groups[0].bowType").value("COMPUESTO"))
                .andExpect(jsonPath("$.groups[0].competitionCategory").value("CM"))
                .andExpect(jsonPath("$.groups[0].entries.length()").value(2))
                .andExpect(jsonPath("$.groups[0].entries[0].athleteName").value("AGUSTIN RODRIGUEZ GUTIERREZ"))
                .andExpect(jsonPath("$.groups[0].entries[0].clubName").value("CLUB ASIRIO DE TIRO CON ARCO"))
                .andExpect(jsonPath("$.groups[0].entries[1].athleteName").value("JUAN NAVARRETE MUÑOZ"));
    }

    @Test
    void latestRankingShouldReturnNotFoundBeforeFirstRausSync() throws Exception {
        mockMvc.perform(get("/api/v1/fata/rankings/{sourceCode}/latest", SOURCE_CODE)
                        .with(user("member").roles("STUDENT")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Todavía no hay un palmarés sincronizado para esta fuente."));
    }

    @Test
    void failedFirstSyncShouldPersistFailureWithoutExposingLatestRankingData() throws Exception {
        String overviewFixture = readFixture("fixtures/fata/raus-index-integration.html");

        when(fataHttpClient.fetch(SOURCE_URL)).thenReturn(overviewFixture);
        when(fataHttpClient.fetch(CATEGORY_URL)).thenThrow(new IllegalStateException("Failed to fetch first FATA category ranking."));

        mockMvc.perform(post("/api/v1/admin/fata/sync/{sourceCode}", SOURCE_CODE)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("Se produjo un error interno del servidor."))
                .andExpect(jsonPath("$.path").value("/api/v1/admin/fata/sync/" + SOURCE_CODE));

        var source = fataSourceRepository.findByCode(SOURCE_CODE).orElseThrow();
        var syncRun = fataSyncRunRepository.findTopBySource_IdOrderByStartedAtDescIdDesc(source.getId()).orElseThrow();

        assertThat(syncRun.getStatus().name()).isEqualTo("FAILED");
        assertThat(syncRun.getFinishedAt()).isEqualTo(java.time.LocalDateTime.of(2026, 7, 3, 12, 0));
        assertThat(syncRun.getErrorMessage()).isEqualTo("Failed to fetch first FATA category ranking.");
        assertThat(fataRankingSnapshotRepository.findAllBySource_IdOrderByFetchedAtDescIdDesc(source.getId())).isEmpty();
        assertThat(fataRankingEntryRepository.findAll()).isEmpty();

        mockMvc.perform(get("/api/v1/fata/rankings/{sourceCode}/latest", SOURCE_CODE)
                        .with(user("member").roles("STUDENT")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Todavía no hay un palmarés sincronizado para esta fuente."));
    }

    @Test
    void latestRankingShouldKeepPreviousSnapshotAfterLaterSyncFailure() throws Exception {
        String overviewFixture = readFixture("fixtures/fata/raus-index-integration.html");
        String categoryFixture = readFixture("fixtures/fata/raus-category-cm-integration.html");
        String detailFixture = readFixture("fixtures/fata/raus-detail-4776.html");

        when(clock.instant()).thenReturn(
                Instant.parse("2026-07-03T12:00:00Z"),
                Instant.parse("2026-07-03T12:00:00Z"),
                Instant.parse("2026-07-03T12:00:00Z"),
                Instant.parse("2026-07-04T18:30:00Z"),
                Instant.parse("2026-07-04T18:30:00Z")
        );
        when(fataHttpClient.fetch(SOURCE_URL)).thenReturn(overviewFixture, overviewFixture);
        when(fataHttpClient.fetch(CATEGORY_URL))
                .thenReturn(categoryFixture)
                .thenThrow(new IllegalStateException("Failed to fetch first FATA category ranking."));
        when(fataHttpClient.fetch(DETAIL_URL)).thenReturn(detailFixture);

        mockMvc.perform(post("/api/v1/admin/fata/sync/{sourceCode}", SOURCE_CODE)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceCode").value(SOURCE_CODE))
                .andExpect(jsonPath("$.status").value("SUCCEEDED"))
                .andExpect(jsonPath("$.entriesImported").value(2));

        var source = fataSourceRepository.findByCode(SOURCE_CODE).orElseThrow();
        var firstSnapshot = fataRankingSnapshotRepository.findTopBySource_IdOrderByFetchedAtDescIdDesc(source.getId()).orElseThrow();

        mockMvc.perform(post("/api/v1/admin/fata/sync/{sourceCode}", SOURCE_CODE)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("Se produjo un error interno del servidor."))
                .andExpect(jsonPath("$.path").value("/api/v1/admin/fata/sync/" + SOURCE_CODE));

        var syncRuns = fataSyncRunRepository.findAllBySource_IdOrderByStartedAtDescIdDesc(source.getId());
        var snapshots = fataRankingSnapshotRepository.findAllBySource_IdOrderByFetchedAtDescIdDesc(source.getId());

        assertThat(syncRuns)
                .hasSize(2)
                .extracting(run -> run.getStatus().name(), run -> run.getErrorMessage())
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("FAILED", "Failed to fetch first FATA category ranking."),
                        org.assertj.core.groups.Tuple.tuple("SUCCEEDED", null)
                );
        assertThat(snapshots).hasSize(1);
        assertThat(snapshots.get(0).getId()).isEqualTo(firstSnapshot.getId());
        assertThat(fataRankingEntryRepository.findAllBySnapshot_IdOrderByRankingPositionAscIdAsc(firstSnapshot.getId())).hasSize(2);

        mockMvc.perform(get("/api/v1/fata/rankings/{sourceCode}/latest", SOURCE_CODE)
                        .with(user("member").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceCode").value(SOURCE_CODE))
                .andExpect(jsonPath("$.fetchedAt").value("2026-07-03T12:00:00"))
                .andExpect(jsonPath("$.totalEntries").value(2))
                .andExpect(jsonPath("$.groups.length()").value(1))
                .andExpect(jsonPath("$.groups[0].category").value("CM"))
                .andExpect(jsonPath("$.groups[0].entries.length()").value(2))
                .andExpect(jsonPath("$.groups[0].entries[0].athleteName").value("AGUSTIN RODRIGUEZ GUTIERREZ"))
                .andExpect(jsonPath("$.groups[0].entries[0].clubName").value("CLUB ASIRIO DE TIRO CON ARCO"))
                .andExpect(jsonPath("$.groups[0].entries[1].athleteName").value("JUAN NAVARRETE MUÑOZ"));
    }

    @Test
    void sourcesShouldExposeLatestFailureWhileKeepingPreviousVisibleSnapshotSummary() throws Exception {
        String overviewFixture = readFixture("fixtures/fata/raus-index-integration.html");
        String categoryFixture = readFixture("fixtures/fata/raus-category-cm-integration.html");
        String detailFixture = readFixture("fixtures/fata/raus-detail-4776.html");

        when(clock.instant()).thenReturn(
                Instant.parse("2026-07-03T12:00:00Z"),
                Instant.parse("2026-07-03T12:00:00Z"),
                Instant.parse("2026-07-03T12:00:00Z"),
                Instant.parse("2026-07-04T18:30:00Z"),
                Instant.parse("2026-07-04T18:30:00Z")
        );
        when(fataHttpClient.fetch(SOURCE_URL)).thenReturn(overviewFixture, overviewFixture);
        when(fataHttpClient.fetch(CATEGORY_URL))
                .thenReturn(categoryFixture)
                .thenThrow(new IllegalStateException("Failed to fetch first FATA category ranking."));
        when(fataHttpClient.fetch(DETAIL_URL)).thenReturn(detailFixture);

        mockMvc.perform(post("/api/v1/admin/fata/sync/{sourceCode}", SOURCE_CODE)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCEEDED"))
                .andExpect(jsonPath("$.entriesImported").value(2));

        mockMvc.perform(post("/api/v1/admin/fata/sync/{sourceCode}", SOURCE_CODE)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isInternalServerError());

        var source = fataSourceRepository.findByCode(SOURCE_CODE).orElseThrow();
        var snapshots = fataRankingSnapshotRepository.findAllBySource_IdOrderByFetchedAtDescIdDesc(source.getId());

        assertThat(snapshots).hasSize(1);
        assertThat(fataRankingEntryRepository.findAllBySnapshot_IdOrderByRankingPositionAscIdAsc(snapshots.get(0).getId())).hasSize(2);

        mockMvc.perform(get("/api/v1/fata/sources")
                        .with(user("member").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].sourceCode").value(hasItem(SOURCE_CODE)))
                .andExpect(jsonPath("$[?(@.sourceCode == '" + SOURCE_CODE + "')].active").value(hasItem(true)))
                .andExpect(jsonPath("$[?(@.sourceCode == '" + SOURCE_CODE + "')].syncSupported").value(hasItem(true)))
                .andExpect(jsonPath("$[?(@.sourceCode == '" + SOURCE_CODE + "')].latestSyncStatus").value(hasItem("FAILED")))
                .andExpect(jsonPath("$[?(@.sourceCode == '" + SOURCE_CODE + "')].latestSyncStartedAt").value(hasItem("2026-07-04T18:30:00")))
                .andExpect(jsonPath("$[?(@.sourceCode == '" + SOURCE_CODE + "')].latestSyncFinishedAt").value(hasItem("2026-07-04T18:30:00")))
                .andExpect(jsonPath("$[?(@.sourceCode == '" + SOURCE_CODE + "')].latestEntryCount").value(hasItem(2)));
    }

    private String readFixture(String classpathLocation) throws IOException {
        ClassPathResource resource = new ClassPathResource(classpathLocation);
        return StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
    }
}
