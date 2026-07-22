package com.club.archery.fata.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.when;

import com.club.archery.fata.domain.FataSource;
import com.club.archery.fata.client.FataHttpClient;
import com.club.archery.fata.infrastructure.FataRankingEntryRepository;
import com.club.archery.fata.infrastructure.FataRankingSnapshotRepository;
import com.club.archery.fata.infrastructure.FataSourceRepository;
import com.club.archery.fata.infrastructure.FataSyncRunRepository;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.core.io.ClassPathResource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.util.StreamUtils;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration")
class AdminFataManagementIntegrationTest {

    private static final String SOURCE_CODE = "FATA_AIRE_LIBRE_2027_LIGA_ANDALUZA";
    private static final String LATEST_RANKING_SOURCE_CODE = "FATA_AIRE_LIBRE_2025_RANKING_ESPEJO";
    private static final String LATEST_RANKING_SOURCE_URL = "https://resultados.fatarco.es/2025/ranking.php";
    private static final String LATEST_RANKING_CATEGORY_URL = LATEST_RANKING_SOURCE_URL + "?categoria=CM";
    private static final String LATEST_RANKING_DETAIL_URL_1743 = LATEST_RANKING_SOURCE_URL + "?detalles=1743";
    private static final String LATEST_RANKING_DETAIL_URL_1592 = LATEST_RANKING_SOURCE_URL + "?detalles=1592";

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
    void resetManagedSourceState() {
        when(clock.getZone()).thenReturn(ZoneOffset.UTC);
        when(clock.instant()).thenReturn(Instant.parse("2026-07-10T18:00:00Z"));
        fataRankingEntryRepository.deleteAll();
        fataRankingSnapshotRepository.deleteAll();
        fataSyncRunRepository.deleteAll();
        fataSourceRepository.findByCode(SOURCE_CODE).ifPresent(source -> fataSourceRepository.delete(source));
        fataSourceRepository.findByCode(LATEST_RANKING_SOURCE_CODE).ifPresent(source -> fataSourceRepository.delete(source));
        fataSourceRepository.findByCode("FATA_SALA_2025_2026").ifPresent(source -> {
            source.setActive(true);
            fataSourceRepository.save(source);
        });
        fataSourceRepository.findByCode("FATA_AIRE_LIBRE_2024_2025").ifPresent(source -> {
            source.setActive(true);
            fataSourceRepository.save(source);
        });
    }

    @Test
    void adminCreatedSourceShouldPersistAndAppearInAdminAndMemberListings() throws Exception {
        mockMvc.perform(post("/api/v1/admin/fata/sources")
                        .with(user("admin").roles("ADMIN"))
                        .contentType("application/json")
                        .content("""
                                {
                                  "name": "Liga andaluza",
                                  "seasonLabel": "2027",
                                  "competitionType": "AIRE_LIBRE",
                                  "sourceUrl": "https://resultados.fatarco.es/2027/resultados.php?competicion=LANDAL27",
                                  "active": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sourceCode").value(SOURCE_CODE))
                .andExpect(jsonPath("$.sourceName").value("Liga andaluza"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.syncSupported").value(true));

        FataSource persistedSource = fataSourceRepository.findByCode(SOURCE_CODE).orElseThrow();
        assertThat(persistedSource.getName()).isEqualTo("Liga andaluza");
        assertThat(persistedSource.getSeasonLabel()).isEqualTo("2027");
        assertThat(persistedSource.getSourceUrl()).isEqualTo("https://resultados.fatarco.es/2027/resultados.php?competicion=LANDAL27");
        assertThat(persistedSource.isActive()).isTrue();

        mockMvc.perform(get("/api/v1/admin/fata/sources").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].sourceCode", hasItem(SOURCE_CODE)))
                .andExpect(jsonPath("$[?(@.sourceCode=='" + SOURCE_CODE + "')].sourceName", hasItem("Liga andaluza")));

        mockMvc.perform(get("/api/v1/fata/sources")
                        .with(user("member").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].sourceCode", hasItem(SOURCE_CODE)))
                .andExpect(jsonPath("$[?(@.sourceCode=='" + SOURCE_CODE + "')].active", hasItem(true)));
    }

    @Test
    void adminCreatedSourceShouldSyncAndExposeLatestRankingToMembers() throws Exception {
        String overviewFixture = readFixture("fixtures/fata/ranking-2025-index-integration.html");
        String categoryFixture = readFixture("fixtures/fata/ranking-2025-category-cm.html");
        String detail1743Fixture = readFixture("fixtures/fata/ranking-2025-detail-1743.html");
        String detail1592Fixture = readFixture("fixtures/fata/ranking-2025-detail-1592.html");

        when(fataHttpClient.fetch(LATEST_RANKING_SOURCE_URL)).thenReturn(overviewFixture);
        when(fataHttpClient.fetch(LATEST_RANKING_CATEGORY_URL)).thenReturn(categoryFixture);
        when(fataHttpClient.fetch(LATEST_RANKING_DETAIL_URL_1743)).thenReturn(detail1743Fixture);
        when(fataHttpClient.fetch(LATEST_RANKING_DETAIL_URL_1592)).thenReturn(detail1592Fixture);

        mockMvc.perform(post("/api/v1/admin/fata/sources")
                        .with(user("admin").roles("ADMIN"))
                        .contentType("application/json")
                        .content("""
                                {
                                  "name": "Ranking espejo",
                                  "seasonLabel": "2025",
                                  "competitionType": "AIRE_LIBRE",
                                  "sourceUrl": "https://resultados.fatarco.es/2025/ranking.php",
                                  "active": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sourceCode").value(LATEST_RANKING_SOURCE_CODE));

        mockMvc.perform(post("/api/v1/admin/fata/sync/{sourceCode}", LATEST_RANKING_SOURCE_CODE)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceCode").value(LATEST_RANKING_SOURCE_CODE))
                .andExpect(jsonPath("$.status").value("SUCCEEDED"))
                .andExpect(jsonPath("$.entriesImported").value(2));

        mockMvc.perform(get("/api/v1/fata/rankings/{sourceCode}/latest", LATEST_RANKING_SOURCE_CODE)
                        .with(user("member").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceCode").value(LATEST_RANKING_SOURCE_CODE))
                .andExpect(jsonPath("$.sourceUrl").value(LATEST_RANKING_SOURCE_URL))
                .andExpect(jsonPath("$.totalEntries").value(2))
                .andExpect(jsonPath("$.groups.length()").value(1))
                .andExpect(jsonPath("$.groups[0].category").value("CM"))
                .andExpect(jsonPath("$.groups[0].entries.length()").value(2))
                .andExpect(jsonPath("$.groups[0].entries[0].athleteName").value("ALVARO DE LOS SANTOS SANCHEZ"))
                .andExpect(jsonPath("$.groups[0].entries[1].athleteName").value("MARTIN REBOLLO GARRIDO"));
    }

    @Test
    void deactivatedSourceShouldRemainVisibleToAdminButDisappearFromMemberListing() throws Exception {
        createManagedSource();

        mockMvc.perform(patch("/api/v1/admin/fata/sources/{sourceCode}/activation", SOURCE_CODE)
                        .with(user("admin").roles("ADMIN"))
                        .contentType("application/json")
                        .content("{" + "\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceCode").value(SOURCE_CODE))
                .andExpect(jsonPath("$.active").value(false));

        assertThat(fataSourceRepository.findByCode(SOURCE_CODE).orElseThrow().isActive()).isFalse();

        mockMvc.perform(get("/api/v1/admin/fata/sources").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].sourceCode", hasItem(SOURCE_CODE)))
                .andExpect(jsonPath("$[?(@.sourceCode=='" + SOURCE_CODE + "')].active", hasItem(false)));

        mockMvc.perform(get("/api/v1/fata/sources")
                        .with(user("member").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].sourceCode").value(org.hamcrest.Matchers.not(hasItem(SOURCE_CODE))));
    }

    @Test
    void deactivatedSourceShouldNotExposeLatestRankingToMembers() throws Exception {
        String overviewFixture = readFixture("fixtures/fata/ranking-2025-index-integration.html");
        String categoryFixture = readFixture("fixtures/fata/ranking-2025-category-cm.html");
        String detail1743Fixture = readFixture("fixtures/fata/ranking-2025-detail-1743.html");
        String detail1592Fixture = readFixture("fixtures/fata/ranking-2025-detail-1592.html");

        when(fataHttpClient.fetch("https://resultados.fatarco.es/2025/ranking.php")).thenReturn(overviewFixture);
        when(fataHttpClient.fetch("https://resultados.fatarco.es/2025/ranking.php?categoria=CM")).thenReturn(categoryFixture);
        when(fataHttpClient.fetch("https://resultados.fatarco.es/2025/ranking.php?detalles=1743")).thenReturn(detail1743Fixture);
        when(fataHttpClient.fetch("https://resultados.fatarco.es/2025/ranking.php?detalles=1592")).thenReturn(detail1592Fixture);

        mockMvc.perform(post("/api/v1/admin/fata/sync/{sourceCode}", "FATA_AIRE_LIBRE_2024_2025")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/admin/fata/sources/{sourceCode}/activation", "FATA_AIRE_LIBRE_2024_2025")
                        .with(user("admin").roles("ADMIN"))
                        .contentType("application/json")
                        .content("{" + "\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(get("/api/v1/fata/rankings/{sourceCode}/latest", "FATA_AIRE_LIBRE_2024_2025")
                        .with(user("member").roles("STUDENT")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("La fuente de palmarés solicitada no existe."));
    }

    @Test
    void createSourceShouldRejectUnsupportedPayloadsAndDuplicates() throws Exception {
        mockMvc.perform(post("/api/v1/admin/fata/sources")
                        .with(user("admin").roles("ADMIN"))
                        .contentType("application/json")
                        .content("""
                                {
                                  "name": "Liga andaluza",
                                  "seasonLabel": "2027",
                                  "competitionType": "AIRE_LIBRE",
                                  "sourceUrl": "http://resultados.fatarco.es/2027/resultados.php?competicion=LANDAL27",
                                  "active": true
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La URL de la fuente FATA debe usar HTTPS."));

        createManagedSource();

        mockMvc.perform(post("/api/v1/admin/fata/sources")
                        .with(user("admin").roles("ADMIN"))
                        .contentType("application/json")
                        .content("""
                                {
                                  "name": "Liga andaluza",
                                  "seasonLabel": "2027",
                                  "competitionType": "AIRE_LIBRE",
                                  "sourceUrl": "https://resultados.fatarco.es/2027/resultados.php?competicion=LANDAL27",
                                  "active": true
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Ya existe una fuente FATA para esa combinación de nombre, temporada y tipo."));
    }

    @Test
    void updateActivationShouldReturnNotFoundForUnknownSource() throws Exception {
        mockMvc.perform(patch("/api/v1/admin/fata/sources/{sourceCode}/activation", "FATA_DESCONOCIDA")
                        .with(user("admin").roles("ADMIN"))
                        .contentType("application/json")
                        .content("{" + "\"active\":false}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("La fuente FATA indicada no existe."));
    }

    @Test
    void updateActivationShouldRejectMissingActiveFlag() throws Exception {
        createManagedSource();

        mockMvc.perform(patch("/api/v1/admin/fata/sources/{sourceCode}/activation", SOURCE_CODE)
                        .with(user("admin").roles("ADMIN"))
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El estado de activación es obligatorio."));
    }

    private void createManagedSource() throws Exception {
        mockMvc.perform(post("/api/v1/admin/fata/sources")
                        .with(user("admin").roles("ADMIN"))
                        .contentType("application/json")
                        .content("""
                                {
                                  "name": "Liga andaluza",
                                  "seasonLabel": "2027",
                                  "competitionType": "AIRE_LIBRE",
                                  "sourceUrl": "https://resultados.fatarco.es/2027/resultados.php?competicion=LANDAL27",
                                  "active": true
                                }
                                """))
                .andExpect(status().isCreated());
    }

    private String readFixture(String classpathLocation) throws Exception {
        ClassPathResource resource = new ClassPathResource(classpathLocation);
        return StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
    }
}
