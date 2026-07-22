package com.club.archery.fata.api;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.club.archery.common.api.GlobalExceptionHandler;
import com.club.archery.fata.api.dto.FataAthleteSearchResponse;
import com.club.archery.fata.api.dto.FataLatestRankingResponse;
import com.club.archery.fata.api.dto.FataRankingEntryResponse;
import com.club.archery.fata.api.dto.FataRankingGroupResponse;
import com.club.archery.fata.api.dto.FataSourceSummaryResponse;
import com.club.archery.fata.application.FataQueryService;
import com.club.archery.reservation.api.ReservationAuthorizationService;
import com.club.archery.security.AuthenticatedMemberPrincipal;
import com.club.archery.security.JwtAuthenticationFilter;
import com.club.archery.security.JwtTokenService;
import com.club.archery.security.MemberAuthenticationService;
import com.club.archery.security.RestAuthenticationEntryPoint;
import com.club.archery.security.SecurityConfig;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = FataController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class, GlobalExceptionHandler.class})
class FataControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FataQueryService fataQueryService;

    @MockBean
    private JwtTokenService jwtTokenService;

    @MockBean
    private MemberAuthenticationService memberAuthenticationService;

    @MockBean
    private ReservationAuthorizationService reservationAuthorizationService;

    @Test
    void listSourcesShouldRequireAuthenticatedMembersAndSerializeSummary() throws Exception {
        authenticate("member-token");
        when(fataQueryService.listSources()).thenReturn(List.of(
                new FataSourceSummaryResponse(
                        "FATA_SALA_2025_2026",
                        "Sala",
                        "2025-2026",
                        "SALA",
                        "https://resultados.fatarco.es/2026/raus.php",
                        true,
                        true,
                        9L,
                        "SUCCEEDED",
                        LocalDateTime.of(2026, 7, 2, 12, 0),
                        LocalDateTime.of(2026, 7, 2, 12, 0),
                        LocalDateTime.of(2026, 7, 2, 12, 0),
                        LocalDateTime.of(2026, 7, 2, 12, 0),
                        2L,
                        null
                )
        ));

        mockMvc.perform(get("/api/v1/fata/sources")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer member-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sourceCode").value("FATA_SALA_2025_2026"))
                .andExpect(jsonPath("$[0].sourceName").value("Sala"))
                .andExpect(jsonPath("$[0].syncSupported").value(true))
                .andExpect(jsonPath("$[0].latestEntryCount").value(2));
    }

    @Test
    void latestRankingShouldRequireAuthenticatedMembersAndSerializeGroups() throws Exception {
        authenticate("member-token");
        when(fataQueryService.getLatestRanking("FATA_SALA_2025_2026")).thenReturn(new FataLatestRankingResponse(
                "FATA_SALA_2025_2026",
                "https://resultados.fatarco.es/2026/raus.php",
                null,
                LocalDateTime.of(2026, 7, 2, 12, 0),
                1,
                List.of(new FataRankingGroupResponse(
                        "CM",
                        "COMPUESTO",
                        "CM",
                        List.of(new FataRankingEntryResponse(1, "AGUSTIN RODRIGUEZ GUTIERREZ", "CLUB ASIRIO DE TIRO CON ARCO", new BigDecimal("1716")))
                ))
        ));

        mockMvc.perform(get("/api/v1/fata/rankings/FATA_SALA_2025_2026/latest")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer member-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceCode").value("FATA_SALA_2025_2026"))
                .andExpect(jsonPath("$.totalEntries").value(1))
                .andExpect(jsonPath("$.groups[0].category").value("CM"))
                .andExpect(jsonPath("$.groups[0].entries[0].clubName").value("CLUB ASIRIO DE TIRO CON ARCO"));
    }

    @Test
    void athleteSearchShouldRequireAuthenticatedMembersAndSerializeMatchingGroups() throws Exception {
        authenticate("member-token");
        when(fataQueryService.searchLatestRankingByAthlete("FATA_SALA_2025_2026", "rodriguez")).thenReturn(new FataAthleteSearchResponse(
                "FATA_SALA_2025_2026",
                "https://resultados.fatarco.es/2026/raus.php",
                null,
                LocalDateTime.of(2026, 7, 2, 12, 0),
                42,
                1,
                List.of(new FataRankingGroupResponse(
                        "CM",
                        "COMPUESTO",
                        "CM",
                        List.of(new FataRankingEntryResponse(1, "AGUSTIN RODRIGUEZ GUTIERREZ", "CLUB ASIRIO DE TIRO CON ARCO", new BigDecimal("1716")))
                ))
        ));

        mockMvc.perform(get("/api/v1/fata/rankings/search")
                        .param("sourceCode", "FATA_SALA_2025_2026")
                        .param("q", "rodriguez")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer member-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceCode").value("FATA_SALA_2025_2026"))
                .andExpect(jsonPath("$.totalPublishedEntries").value(42))
                .andExpect(jsonPath("$.totalMatchingEntries").value(1))
                .andExpect(jsonPath("$.groups[0].entries[0].athleteName").value("AGUSTIN RODRIGUEZ GUTIERREZ"));
    }

    private void authenticate(String token) {
        AuthenticatedMemberPrincipal principal = new AuthenticatedMemberPrincipal(
                7L,
                "member@example.com",
                "ACTIVE",
                List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))
        );
        when(jwtTokenService.extractMemberId(token)).thenReturn(7L);
        when(memberAuthenticationService.loadActivePrincipal(7L)).thenReturn(java.util.Optional.of(principal));
    }
}
