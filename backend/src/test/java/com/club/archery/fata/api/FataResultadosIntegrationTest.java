package com.club.archery.fata.api;

import static org.assertj.core.api.Assertions.assertThat;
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
class FataResultadosIntegrationTest {

    private static final String SOURCE_CODE = "FATA_AIRE_LIBRE_2026";
    private static final String SOURCE_URL = "https://resultados.fatarco.es/2026/resultados.php?competicion=LANDAL26";
    private static final String CATEGORY_URL = SOURCE_URL + "&categoria=COMPUESTO+ABSOLUTO+HOMBRES";
    private static final String DETAIL_URL_531 = SOURCE_URL + "&detalles=531";
    private static final String DETAIL_URL_532 = SOURCE_URL + "&detalles=532";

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
        when(clock.instant()).thenReturn(Instant.parse("2026-07-07T18:00:00Z"));
        fataRankingEntryRepository.deleteAll();
        fataRankingSnapshotRepository.deleteAll();
        fataSyncRunRepository.deleteAll();
    }

    @Test
    void syncAndLatestRankingShouldProveResultadosVerticalPathWithPersistedData() throws Exception {
        String overviewFixture = readFixture("fixtures/fata/resultados-landal26-index-integration.html");
        String categoryFixture = readFixture("fixtures/fata/resultados-landal26-category-compuesto-absoluto-hombres.html");
        String detail531Fixture = readFixture("fixtures/fata/resultados-landal26-detail-531.html");
        String detail532Fixture = readFixture("fixtures/fata/resultados-landal26-detail-532.html");

        when(fataHttpClient.fetch(SOURCE_URL)).thenReturn(overviewFixture);
        when(fataHttpClient.fetch(CATEGORY_URL)).thenReturn(categoryFixture);
        when(fataHttpClient.fetch(DETAIL_URL_531)).thenReturn(detail531Fixture);
        when(fataHttpClient.fetch(DETAIL_URL_532)).thenReturn(detail532Fixture);

        mockMvc.perform(get("/api/v1/fata/rankings/{sourceCode}/latest", SOURCE_CODE)
                        .with(user("member").roles("STUDENT")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Todavía no hay un palmarés sincronizado para esta fuente."));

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
        assertThat(syncRun.getFinishedAt()).isEqualTo(java.time.LocalDateTime.of(2026, 7, 7, 18, 0));
        assertThat(snapshot.getRawPayload()).isEqualTo(overviewFixture);
        assertThat(entries)
                .hasSize(2)
                .extracting(entry -> entry.getRankingPosition(), entry -> entry.getAthleteName(), entry -> entry.getClubName())
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(1, "RAPHAEL AMAR MATEJKA", "CLUB ASIRIO DE TIRO CON ARCO"),
                        org.assertj.core.groups.Tuple.tuple(2, "ALVARO DE LOS SANTOS SANCHEZ", "CLUB ASIRIO DE TIRO CON ARCO")
                );
        assertThat(entries.get(0).getCategory()).isEqualTo("COMPUESTO ABSOLUTO HOMBRES");
        assertThat(entries.get(0).getCompetitionCategory()).isEqualTo("ABSOLUTO HOMBRES");
        assertThat(entries.get(0).getPoints()).isEqualByComparingTo(new BigDecimal("66"));
        assertThat(entries.get(1).getPoints()).isEqualByComparingTo(new BigDecimal("60"));

        mockMvc.perform(get("/api/v1/fata/rankings/{sourceCode}/latest", SOURCE_CODE)
                        .with(user("member").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceCode").value(SOURCE_CODE))
                .andExpect(jsonPath("$.totalEntries").value(2))
                .andExpect(jsonPath("$.groups.length()").value(1))
                .andExpect(jsonPath("$.groups[0].category").value("COMPUESTO ABSOLUTO HOMBRES"))
                .andExpect(jsonPath("$.groups[0].bowType").value("COMPUESTO"))
                .andExpect(jsonPath("$.groups[0].competitionCategory").value("ABSOLUTO HOMBRES"))
                .andExpect(jsonPath("$.groups[0].entries.length()").value(2))
                .andExpect(jsonPath("$.groups[0].entries[0].athleteName").value("RAPHAEL AMAR MATEJKA"))
                .andExpect(jsonPath("$.groups[0].entries[0].clubName").value("CLUB ASIRIO DE TIRO CON ARCO"))
                .andExpect(jsonPath("$.groups[0].entries[1].athleteName").value("ALVARO DE LOS SANTOS SANCHEZ"));
    }

    @Test
    void failedFirstSyncShouldPersistResultadosFailureWithoutExposingLatestRankingData() throws Exception {
        String overviewFixture = readFixture("fixtures/fata/resultados-landal26-index-integration.html");
        String categoryFixture = readFixture("fixtures/fata/resultados-landal26-category-compuesto-absoluto-hombres.html");

        when(fataHttpClient.fetch(SOURCE_URL)).thenReturn(overviewFixture);
        when(fataHttpClient.fetch(CATEGORY_URL)).thenReturn(categoryFixture);
        when(fataHttpClient.fetch(DETAIL_URL_531)).thenReturn("<html><body><div class='container-fluid'><p>broken detail</p></div></body></html>");

        mockMvc.perform(post("/api/v1/admin/fata/sync/{sourceCode}", SOURCE_CODE)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("BAD_GATEWAY"))
                .andExpect(jsonPath("$.message").value("No se encontraron los datos del deportista en la página de detalles de resultados.php."))
                .andExpect(jsonPath("$.path").value("/api/v1/admin/fata/sync/" + SOURCE_CODE));

        var source = fataSourceRepository.findByCode(SOURCE_CODE).orElseThrow();
        var syncRun = fataSyncRunRepository.findTopBySource_IdOrderByStartedAtDescIdDesc(source.getId()).orElseThrow();

        assertThat(syncRun.getStatus().name()).isEqualTo("FAILED");
        assertThat(syncRun.getFinishedAt()).isEqualTo(java.time.LocalDateTime.of(2026, 7, 7, 18, 0));
        assertThat(syncRun.getErrorMessage()).isEqualTo("No se encontraron los datos del deportista en la página de detalles de resultados.php.");
        assertThat(fataRankingSnapshotRepository.findAllBySource_IdOrderByFetchedAtDescIdDesc(source.getId())).isEmpty();
        assertThat(fataRankingEntryRepository.findAll()).isEmpty();

        mockMvc.perform(get("/api/v1/fata/rankings/{sourceCode}/latest", SOURCE_CODE)
                        .with(user("member").roles("STUDENT")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Todavía no hay un palmarés sincronizado para esta fuente."));
    }

    private String readFixture(String classpathLocation) throws IOException {
        ClassPathResource resource = new ClassPathResource(classpathLocation);
        return StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
    }
}
