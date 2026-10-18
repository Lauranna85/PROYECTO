package com.club.archery.fata.api;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.club.archery.common.api.GlobalExceptionHandler;
import com.club.archery.fata.application.FataQueryService;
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

@WebMvcTest(controllers = FataController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class, GlobalExceptionHandler.class})
class FataControllerSecurityTest {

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
    void listSourcesShouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/fata/sources"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(fataQueryService);
    }

    @Test
    void latestRankingShouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/fata/rankings/FATA_SALA_2025_2026/latest"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(fataQueryService);
    }

    @Test
    void athleteSearchShouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/fata/rankings/search")
                        .param("sourceCode", "FATA_SALA_2025_2026")
                        .param("q", "rodriguez"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(fataQueryService);
    }

    @Test
    void fataQueriesShouldAllowAuthenticatedMembers() throws Exception {
        authenticate("member-token");
        when(fataQueryService.listSources()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/fata/sources")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer member-token"))
                .andExpect(status().isOk());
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
