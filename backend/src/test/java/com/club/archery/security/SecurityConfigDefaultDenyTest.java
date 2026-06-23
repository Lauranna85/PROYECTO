package com.club.archery.security;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.club.archery.common.api.GlobalExceptionHandler;
import com.club.archery.reservation.api.ReservationAuthorizationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = SecurityConfigDefaultDenyTest.UnlistedRouteController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class, GlobalExceptionHandler.class})
class SecurityConfigDefaultDenyTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtTokenService jwtTokenService;

    @MockBean
    private MemberAuthenticationService memberAuthenticationService;

    @MockBean
    private ReservationAuthorizationService reservationAuthorizationService;

    @Test
    void unlistedRouteShouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/probe/unlisted"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unlistedRouteShouldBeDeniedEvenForAuthenticatedMembers() throws Exception {
        AuthenticatedMemberPrincipal principal = new AuthenticatedMemberPrincipal(
                7L,
                "member@example.com",
                "ACTIVE",
                java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_STUDENT"))
        );
        when(jwtTokenService.extractMemberId("valid-token")).thenReturn(7L);
        when(memberAuthenticationService.loadActivePrincipal(7L)).thenReturn(java.util.Optional.of(principal));

        mockMvc.perform(get("/api/v1/probe/unlisted")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer valid-token"))
                .andExpect(status().isForbidden());
    }

    @RestController
    static class UnlistedRouteController {

        @GetMapping("/api/v1/probe/unlisted")
        String unlistedRoute() {
            return "ok";
        }
    }
}
