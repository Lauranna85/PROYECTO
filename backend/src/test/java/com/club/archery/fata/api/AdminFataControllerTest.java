package com.club.archery.fata.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.club.archery.common.api.GlobalExceptionHandler;
import com.club.archery.fata.api.dto.AdminFataSourceResponse;
import com.club.archery.fata.api.dto.FataSyncResponse;
import com.club.archery.fata.api.dto.FataSyncRunSummaryResponse;
import com.club.archery.fata.application.FataAdminService;
import com.club.archery.fata.application.FataSyncService;
import com.club.archery.reservation.api.ReservationAuthorizationService;
import com.club.archery.security.AuthenticatedMemberPrincipal;
import com.club.archery.security.JwtAuthenticationFilter;
import com.club.archery.security.JwtTokenService;
import com.club.archery.security.MemberAuthenticationService;
import com.club.archery.security.RestAuthenticationEntryPoint;
import com.club.archery.security.SecurityConfig;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = AdminFataController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class, GlobalExceptionHandler.class})
class AdminFataControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FataAdminService fataAdminService;

    @MockBean
    private FataSyncService fataSyncService;

    @MockBean
    private JwtTokenService jwtTokenService;

    @MockBean
    private MemberAuthenticationService memberAuthenticationService;

    @MockBean
    private ReservationAuthorizationService reservationAuthorizationService;

    @Test
    void syncShouldRequireAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/admin/fata/sync/FATA_SALA_2025_2026"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Se requiere autenticacion para acceder a este recurso."));

        verifyNoInteractions(fataAdminService, fataSyncService);
    }

    @Test
    void syncShouldRejectNonAdminMembers() throws Exception {
        authenticate("student-token", 7L, "ROLE_STUDENT");

        mockMvc.perform(post("/api/v1/admin/fata/sync/FATA_SALA_2025_2026")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer student-token"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(fataAdminService, fataSyncService);
    }

    @Test
    void listSourcesShouldAllowAdmins() throws Exception {
        authenticate("admin-token", 1L, "ROLE_ADMIN");
        when(fataAdminService.listSources()).thenReturn(List.of(new AdminFataSourceResponse(
                "FATA_SALA_2025_2026",
                "Sala",
                "2025-2026",
                "SALA",
                "https://resultados.fatarco.es/2026/raus.php",
                true,
                true,
                9L,
                "FAILED",
                LocalDateTime.of(2026, 7, 8, 10, 0),
                LocalDateTime.of(2026, 7, 8, 10, 1),
                LocalDateTime.of(2026, 7, 7, 8, 0),
                LocalDateTime.of(2026, 7, 7, 8, 0),
                24L,
                "FATA site unavailable",
                List.of(new FataSyncRunSummaryResponse(9L, "FAILED", LocalDateTime.of(2026, 7, 8, 10, 0), LocalDateTime.of(2026, 7, 8, 10, 1), null, "FATA site unavailable"))
        )));

        mockMvc.perform(get("/api/v1/admin/fata/sources")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sourceName").value("Sala"))
                .andExpect(jsonPath("$[0].recentRuns[0].status").value("FAILED"));

        verify(fataAdminService).listSources();
    }

    @Test
    void createSourceShouldAllowAdmins() throws Exception {
        authenticate("admin-token", 1L, "ROLE_ADMIN");
        when(fataAdminService.createSource(any())).thenReturn(new AdminFataSourceResponse(
                "FATA_AIRE_LIBRE_2027_LIGA_ANDALUZA",
                "Liga andaluza",
                "2027",
                "AIRE_LIBRE",
                "https://resultados.fatarco.es/2027/resultados.php",
                true,
                true,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                List.of()
        ));

        mockMvc.perform(post("/api/v1/admin/fata/sources")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Liga andaluza",
                                  "seasonLabel": "2027",
                                  "competitionType": "AIRE_LIBRE",
                                  "sourceUrl": "https://resultados.fatarco.es/2027/resultados.php",
                                  "active": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sourceCode").value("FATA_AIRE_LIBRE_2027_LIGA_ANDALUZA"));
    }

    @Test
    void updateSourceActivationShouldAllowAdmins() throws Exception {
        authenticate("admin-token", 1L, "ROLE_ADMIN");
        when(fataAdminService.updateSourceActivation("FATA_SALA_2025_2026", false)).thenReturn(new AdminFataSourceResponse(
                "FATA_SALA_2025_2026",
                "Sala",
                "2025-2026",
                "SALA",
                "https://resultados.fatarco.es/2026/raus.php",
                false,
                true,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                List.of()
        ));

        mockMvc.perform(patch("/api/v1/admin/fata/sources/FATA_SALA_2025_2026/activation")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void syncShouldAllowAdmins() throws Exception {
        authenticate("admin-token", 1L, "ROLE_ADMIN");
        when(fataSyncService.syncSource("FATA_SALA_2025_2026")).thenReturn(new FataSyncResponse(
                9L,
                10L,
                "FATA_SALA_2025_2026",
                "SUCCEEDED",
                LocalDateTime.of(2026, 7, 2, 12, 0),
                LocalDateTime.of(2026, 7, 2, 12, 1),
                2
        ));

        mockMvc.perform(post("/api/v1/admin/fata/sync/FATA_SALA_2025_2026")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.syncRunId").value(9))
                .andExpect(jsonPath("$.snapshotId").value(10))
                .andExpect(jsonPath("$.status").value("SUCCEEDED"));

        verify(fataSyncService).syncSource("FATA_SALA_2025_2026");
    }

    private void authenticate(String token, Long memberId, String role) {
        AuthenticatedMemberPrincipal principal = new AuthenticatedMemberPrincipal(
                memberId,
                role.toLowerCase() + "@example.com",
                "ACTIVE",
                List.of(new SimpleGrantedAuthority(role))
        );
        when(jwtTokenService.extractMemberId(token)).thenReturn(memberId);
        when(memberAuthenticationService.loadActivePrincipal(memberId)).thenReturn(java.util.Optional.of(principal));
    }
}
