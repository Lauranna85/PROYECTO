package com.club.archery.reservation.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.club.archery.common.api.GlobalExceptionHandler;
import com.club.archery.reservation.api.dto.AdminReservationSummaryResponse;
import com.club.archery.reservation.application.ReservationService;
import com.club.archery.security.AuthenticatedMemberPrincipal;
import com.club.archery.security.JwtAuthenticationFilter;
import com.club.archery.security.JwtTokenService;
import com.club.archery.security.MemberAuthenticationService;
import com.club.archery.security.RestAuthenticationEntryPoint;
import com.club.archery.security.SecurityConfig;
import java.time.LocalDate;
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

@WebMvcTest(controllers = AdminReservationController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class, GlobalExceptionHandler.class})
class AdminReservationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ReservationService reservationService;

    @MockBean
    private JwtTokenService jwtTokenService;

    @MockBean
    private MemberAuthenticationService memberAuthenticationService;

    @MockBean
    private ReservationAuthorizationService reservationAuthorizationService;

    @Test
    void listReservationsShouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/admin/reservations"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Se requiere autenticacion para acceder a este recurso."));

        verifyNoInteractions(reservationService);
    }

    @Test
    void listReservationsShouldRejectNonAdminMembers() throws Exception {
        when(jwtTokenService.extractMemberId("monitor-token")).thenReturn(8L);
        when(memberAuthenticationService.loadActivePrincipal(8L)).thenReturn(java.util.Optional.of(monitorPrincipal()));

        mockMvc.perform(get("/api/v1/admin/reservations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer monitor-token"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(reservationService);
    }

    @Test
    void listReservationsShouldAllowAdmins() throws Exception {
        when(reservationService.getAdminReservationOverview()).thenReturn(List.of(new AdminReservationSummaryResponse(
                44L,
                7L,
                "Alice Archer",
                1L,
                "TARGET-1",
                LocalDate.of(2026, 7, 1),
                "MORNING",
                "APPROVED",
                "STUDENT_REQUEST",
                1L,
                LocalDateTime.of(2026, 6, 30, 12, 0),
                "Needs lane practice",
                LocalDateTime.of(2026, 6, 30, 10, 0),
                LocalDateTime.of(2026, 6, 30, 12, 0)
        )));
        when(jwtTokenService.extractMemberId("admin-token")).thenReturn(1L);
        when(memberAuthenticationService.loadActivePrincipal(1L)).thenReturn(java.util.Optional.of(adminPrincipal()));

        mockMvc.perform(get("/api/v1/admin/reservations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reservationId").value(44))
                .andExpect(jsonPath("$[0].memberFullName").value("Alice Archer"))
                .andExpect(jsonPath("$[0].status").value("APPROVED"));

        verify(reservationService).getAdminReservationOverview();
    }

    private AuthenticatedMemberPrincipal monitorPrincipal() {
        return new AuthenticatedMemberPrincipal(
                8L,
                "monitor@example.com",
                "ACTIVE",
                List.of(new SimpleGrantedAuthority("ROLE_MONITOR"))
        );
    }

    private AuthenticatedMemberPrincipal adminPrincipal() {
        return new AuthenticatedMemberPrincipal(
                1L,
                "admin@example.com",
                "ACTIVE",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
        );
    }
}
