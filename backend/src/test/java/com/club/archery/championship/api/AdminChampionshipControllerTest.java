package com.club.archery.championship.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.club.archery.championship.api.dto.AdminChampionshipResponse;
import com.club.archery.championship.api.dto.ChampionshipResultResponse;
import com.club.archery.championship.application.ChampionshipConflictException;
import com.club.archery.championship.application.ChampionshipNotFoundException;
import com.club.archery.championship.application.ChampionshipService;
import com.club.archery.common.api.GlobalExceptionHandler;
import com.club.archery.reservation.api.ReservationAuthorizationService;
import com.club.archery.security.AuthenticatedMemberPrincipal;
import com.club.archery.security.JwtAuthenticationFilter;
import com.club.archery.security.JwtTokenService;
import com.club.archery.security.MemberAuthenticationService;
import com.club.archery.security.RestAuthenticationEntryPoint;
import com.club.archery.security.SecurityConfig;
import java.time.LocalDate;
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

@WebMvcTest(controllers = AdminChampionshipController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class, GlobalExceptionHandler.class})
class AdminChampionshipControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ChampionshipService championshipService;

    @MockBean
    private JwtTokenService jwtTokenService;

    @MockBean
    private MemberAuthenticationService memberAuthenticationService;

    @MockBean
    private ReservationAuthorizationService reservationAuthorizationService;

    @Test
    void createChampionshipShouldRequireAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/admin/championships")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateRequest()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Se requiere autenticacion para acceder a este recurso."));

        verifyNoInteractions(championshipService);
    }

    @Test
    void createChampionshipShouldRejectNonAdminMembers() throws Exception {
        authenticate("student-token", 7L, "ROLE_STUDENT");

        mockMvc.perform(post("/api/v1/admin/championships")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer student-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateRequest()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(championshipService);
    }

    @Test
    void createChampionshipShouldAllowAdmins() throws Exception {
        authenticate("admin-token", 1L, "ROLE_ADMIN");
        when(championshipService.createChampionship(any())).thenReturn(new AdminChampionshipResponse(
                9L,
                "Spring Open",
                "TARGET",
                "OUTDOOR",
                "Madrid",
                LocalDate.of(2026, 7, 10),
                LocalDate.of(2026, 7, 12),
                "MANUAL",
                "https://club.example/championships/spring-open",
                true
        ));

        mockMvc.perform(post("/api/v1/admin/championships")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateRequest()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(9))
                .andExpect(jsonPath("$.name").value("Spring Open"))
                .andExpect(jsonPath("$.sourceType").value("MANUAL"))
                .andExpect(jsonPath("$.active").value(true));

        verify(championshipService).createChampionship(any());
    }

    @Test
    void createChampionshipShouldReturnConflictForInvalidDateRange() throws Exception {
        authenticate("admin-token", 1L, "ROLE_ADMIN");
        when(championshipService.createChampionship(any()))
                .thenThrow(new ChampionshipConflictException("La fecha de finalizacion del campeonato debe ser igual o posterior a la fecha de inicio."));

        mockMvc.perform(post("/api/v1/admin/championships")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidDateRangeRequest()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CHAMPIONSHIP_CONFLICT"))
                .andExpect(jsonPath("$.message").value("La fecha de finalizacion del campeonato debe ser igual o posterior a la fecha de inicio."))
                .andExpect(jsonPath("$.path").value("/api/v1/admin/championships"));
    }

    @Test
    void upsertResultShouldRequireAuthentication() throws Exception {
        mockMvc.perform(put("/api/v1/admin/championships/9/results/7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpsertResultRequest()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Se requiere autenticacion para acceder a este recurso."));

        verifyNoInteractions(championshipService);
    }

    @Test
    void upsertResultShouldRejectNonAdminMembers() throws Exception {
        authenticate("student-token", 7L, "ROLE_STUDENT");

        mockMvc.perform(put("/api/v1/admin/championships/9/results/7")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer student-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpsertResultRequest()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(championshipService);
    }

    @Test
    void upsertResultShouldAllowAdmins() throws Exception {
        authenticate("admin-token", 1L, "ROLE_ADMIN");
        when(championshipService.upsertResult(any(), any(), any())).thenReturn(new ChampionshipResultResponse(
                15L,
                9L,
                "Spring Open",
                7L,
                "Ada Archer",
                1,
                680,
                true,
                "National record"
        ));

        mockMvc.perform(put("/api/v1/admin/championships/9/results/7")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpsertResultRequest()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultId").value(15))
                .andExpect(jsonPath("$.championshipId").value(9))
                .andExpect(jsonPath("$.memberId").value(7))
                .andExpect(jsonPath("$.rankingPosition").value(1))
                .andExpect(jsonPath("$.score").value(680))
                .andExpect(jsonPath("$.wonChampionship").value(true))
                .andExpect(jsonPath("$.notes").value("National record"));

        verify(championshipService).upsertResult(any(), any(), any());
    }

    @Test
    void upsertResultShouldReturnNotFoundWhenChampionshipDoesNotExist() throws Exception {
        authenticate("admin-token", 1L, "ROLE_ADMIN");
        when(championshipService.upsertResult(any(), any(), any()))
                .thenThrow(new ChampionshipNotFoundException(99L));

        mockMvc.perform(put("/api/v1/admin/championships/99/results/7")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpsertResultRequest()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHAMPIONSHIP_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("No se encontro el campeonato 99."))
                .andExpect(jsonPath("$.path").value("/api/v1/admin/championships/99/results/7"));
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

    private String validCreateRequest() {
        return """
                {
                  "name": "Spring Open",
                  "modality": "TARGET",
                  "environmentType": "OUTDOOR",
                  "location": "Madrid",
                  "startDate": "2026-07-10",
                  "endDate": "2026-07-12",
                  "externalUrl": "https://club.example/championships/spring-open",
                  "active": true
                }
                """;
    }

    private String invalidDateRangeRequest() {
        return """
                {
                  "name": "Broken Range Open",
                  "modality": "TARGET",
                  "environmentType": "OUTDOOR",
                  "location": "Madrid",
                  "startDate": "2026-07-12",
                  "endDate": "2026-07-10",
                  "externalUrl": "https://club.example/championships/broken-range-open",
                  "active": true
                }
                """;
    }

    private String validUpsertResultRequest() {
        return """
                {
                  "rankingPosition": 1,
                  "score": 680,
                  "wonChampionship": true,
                  "notes": "National record"
                }
                """;
    }
}
