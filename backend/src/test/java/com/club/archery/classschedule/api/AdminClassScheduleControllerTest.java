package com.club.archery.classschedule.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.club.archery.classschedule.api.dto.AdminClassDeletionResponse;
import com.club.archery.classschedule.api.dto.AdminClassSessionSummaryResponse;
import com.club.archery.classschedule.application.ClassScheduleService;
import com.club.archery.common.api.GlobalExceptionHandler;
import com.club.archery.reservation.api.ReservationAuthorizationService;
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

@WebMvcTest(controllers = AdminClassScheduleController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class, GlobalExceptionHandler.class})
class AdminClassScheduleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ClassScheduleService classScheduleService;

    @MockBean
    private JwtTokenService jwtTokenService;

    @MockBean
    private MemberAuthenticationService memberAuthenticationService;

    @MockBean
    private ReservationAuthorizationService reservationAuthorizationService;

    @Test
    void listMonitorSessionsShouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/admin/classes").param("date", "2026-07-15"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(classScheduleService);
    }

    @Test
    void listMonitorSessionsShouldRejectNonAdminMembers() throws Exception {
        authenticate("monitor-token", monitorPrincipal());

        mockMvc.perform(get("/api/v1/admin/classes")
                        .param("date", "2026-07-15")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer monitor-token"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(classScheduleService);
    }

    @Test
    void listMonitorSessionsShouldAllowAdmins() throws Exception {
        authenticate("admin-token", adminPrincipal());
        when(classScheduleService.listAdminMonitorSessionsByDate(eq(LocalDate.parse("2026-07-15")), any()))
                .thenReturn(List.of(new AdminClassSessionSummaryResponse(
                        41L,
                        LocalDate.of(2026, 7, 15),
                        "MORNING",
                        "RECURVE",
                        "OLYMPIC",
                        "PUBLISHED",
                        7L,
                        "Monitor Uno",
                        "Trabajo técnico",
                        null,
                        null,
                        1,
                        2,
                        0,
                        LocalDateTime.of(2026, 7, 10, 9, 0),
                        LocalDateTime.of(2026, 7, 10, 9, 0)
                )));

        mockMvc.perform(get("/api/v1/admin/classes")
                        .param("date", "2026-07-15")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(41))
                .andExpect(jsonPath("$[0].createdByMonitorName").value("Monitor Uno"))
                .andExpect(jsonPath("$[0].confirmedEnrollments").value(2));

        verify(classScheduleService).listAdminMonitorSessionsByDate(eq(LocalDate.parse("2026-07-15")), any());
    }

    @Test
    void hardDeleteSessionShouldRequireAuthentication() throws Exception {
        mockMvc.perform(delete("/api/v1/admin/classes/41"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(classScheduleService);
    }

    @Test
    void hardDeleteSessionShouldRejectNonAdminMembers() throws Exception {
        authenticate("monitor-token", monitorPrincipal());

        mockMvc.perform(delete("/api/v1/admin/classes/41")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer monitor-token"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(classScheduleService);
    }

    @Test
    void hardDeleteSessionShouldAllowAdmins() throws Exception {
        authenticate("admin-token", adminPrincipal());
        when(classScheduleService.hardDeleteSessionAsAdmin(eq(41L), any()))
                .thenReturn(new AdminClassDeletionResponse(41L, 3, "La clase y sus inscripciones asociadas se eliminaron definitivamente."));

        mockMvc.perform(delete("/api/v1/admin/classes/41")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.classSessionId").value(41))
                .andExpect(jsonPath("$.deletedEnrollments").value(3));

        verify(classScheduleService).hardDeleteSessionAsAdmin(eq(41L), any());
    }

    private void authenticate(String token, AuthenticatedMemberPrincipal principal) {
        when(jwtTokenService.extractMemberId(token)).thenReturn(principal.memberId());
        when(memberAuthenticationService.loadActivePrincipal(principal.memberId()))
                .thenReturn(java.util.Optional.of(principal));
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
