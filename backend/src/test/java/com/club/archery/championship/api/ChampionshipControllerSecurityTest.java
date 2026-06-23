package com.club.archery.championship.api;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.club.archery.championship.api.dto.ChampionshipParticipationNoticeResponse;
import com.club.archery.championship.application.ChampionshipService;
import com.club.archery.common.api.GlobalExceptionHandler;
import com.club.archery.reservation.api.ReservationAuthorizationService;
import com.club.archery.security.AuthenticatedMemberPrincipal;
import com.club.archery.security.JwtAuthenticationFilter;
import com.club.archery.security.JwtTokenService;
import com.club.archery.security.MemberAuthenticationService;
import com.club.archery.security.RestAuthenticationEntryPoint;
import com.club.archery.security.SecurityConfig;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = ChampionshipController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class, GlobalExceptionHandler.class})
class ChampionshipControllerSecurityTest {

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
    void listChampionshipsShouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/championships"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(championshipService);
    }

    @Test
    void listChampionshipsShouldAllowAuthenticatedMembers() throws Exception {
        authenticate("member-token");
        when(championshipService.listChampionships(null, null)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/championships")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer member-token"))
                .andExpect(status().isOk());
    }

    @Test
    void championshipDetailShouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/championships/5"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void participationNoticeShouldAllowAuthenticatedMembers() throws Exception {
        authenticate("member-token");
        when(championshipService.createParticipationNotice(org.mockito.ArgumentMatchers.eq(5L), org.mockito.ArgumentMatchers.eq(7L), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new ChampionshipParticipationNoticeResponse(1L, 5L, 7L, "Ready", java.time.LocalDateTime.now(), java.time.LocalDateTime.now()));

        mockMvc.perform(post("/api/v1/championships/5/participation-notices")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "notes": "Ready"
                                }
                                """)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer member-token"))
                .andExpect(status().isOk());
    }

    @Test
    void resultsShouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/championships/results"))
                .andExpect(status().isUnauthorized());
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
