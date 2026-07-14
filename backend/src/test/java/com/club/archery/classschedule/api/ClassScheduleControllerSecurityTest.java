package com.club.archery.classschedule.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.club.archery.classschedule.api.dto.ClassEnrollmentReviewResponse;
import com.club.archery.classschedule.api.dto.ClassSessionStudentEnrollmentResponse;
import com.club.archery.classschedule.api.dto.ClassSessionSummaryResponse;
import com.club.archery.classschedule.application.ClassScheduleAccessDeniedException;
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

@WebMvcTest(controllers = ClassScheduleController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class, GlobalExceptionHandler.class})
class ClassScheduleControllerSecurityTest {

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
    void listSessionsShouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/classes"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(classScheduleService);
    }

    @Test
    void listSessionsShouldAllowAuthenticatedMembers() throws Exception {
        authenticate("member-token", principalWithRoles("ROLE_STUDENT"));
        when(classScheduleService.listSessions(eq(7L), any())).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/classes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer member-token"))
                .andExpect(status().isOk());

        verify(classScheduleService).listSessions(eq(7L), any());
    }

    @Test
    void listSessionsShouldReturnMonitorScopedData() throws Exception {
        authenticate("monitor-token", principalWithRoles("ROLE_MONITOR"));
        when(classScheduleService.listSessions(eq(7L), any())).thenReturn(List.of(new ClassSessionSummaryResponse(
                15L,
                LocalDate.of(2026, 7, 7),
                "MORNING",
                "RECURVE",
                "OLYMPIC",
                "PUBLISHED",
                7L,
                "Monitor Member",
                "Monitor-only class",
                null,
                null,
                1,
                1,
                0,
                null,
                null,
                List.of(new ClassSessionStudentEnrollmentResponse(31L, 22L, "Student Monitor", "CONFIRMED"))
        )));

        mockMvc.perform(get("/api/v1/classes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer monitor-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(15))
                .andExpect(jsonPath("$[0].createdByMonitorId").value(7))
                .andExpect(jsonPath("$[0].createdByMonitorName").value("Monitor Member"))
                .andExpect(jsonPath("$[0].studentEnrollments[0].studentName").value("Student Monitor"));

        verify(classScheduleService).listSessions(eq(7L), any());
    }

    @Test
    void createSessionShouldRejectStudents() throws Exception {
        authenticate("student-token", principalWithRoles("ROLE_STUDENT"));

        mockMvc.perform(post("/api/v1/classes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer student-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void createSessionShouldAllowMonitors() throws Exception {
        LocalDate futureDate = LocalDate.now().plusDays(1);

        authenticate("monitor-token", principalWithRoles("ROLE_MONITOR"));
        when(classScheduleService.createSession(eq(7L), any(), any())).thenReturn(new ClassSessionSummaryResponse(
                15L,
                futureDate,
                "MORNING",
                "RECURVE",
                "OLYMPIC",
                "PUBLISHED",
                7L,
                "Monitor Member",
                "Intro class",
                null,
                null,
                0,
                0,
                0,
                null,
                null,
                List.of()
        ));

        mockMvc.perform(post("/api/v1/classes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer monitor-token")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "classDate": "%s",
                                  "timeSlot": "MORNING",
                                  "bowType": "RECURVE",
                                  "bowCategory": "OLYMPIC",
                                  "notes": "Intro class"
                                }
                                """.formatted(futureDate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(15));

        verify(classScheduleService).createSession(eq(7L), any(), any());
    }

    @Test
    void pendingEnrollmentsShouldRejectStudents() throws Exception {
        authenticate("student-token", principalWithRoles("ROLE_STUDENT"));

        mockMvc.perform(get("/api/v1/classes/pending-enrollments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer student-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void pendingEnrollmentsShouldAllowMonitors() throws Exception {
        authenticate("monitor-token", principalWithRoles("ROLE_MONITOR"));
        when(classScheduleService.listPendingEnrollments(eq(7L), any())).thenReturn(List.of(new ClassEnrollmentReviewResponse(
                9L,
                5L,
                LocalDate.of(2026, 6, 24),
                "MORNING",
                "RECURVE",
                "OLYMPIC",
                11L,
                "Student Member",
                "REQUESTED",
                LocalDateTime.of(2026, 6, 21, 9, 30),
                "Needs form review"
        )));

        mockMvc.perform(get("/api/v1/classes/pending-enrollments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer monitor-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].enrollmentId").value(9));

        verify(classScheduleService).listPendingEnrollments(eq(7L), any());
    }

    @Test
    void pendingEnrollmentsShouldReturnOnlyOwnMonitorItems() throws Exception {
        authenticate("monitor-token", principalWithRoles("ROLE_MONITOR"));
        when(classScheduleService.listPendingEnrollments(eq(7L), any())).thenReturn(List.of(new ClassEnrollmentReviewResponse(
                19L,
                8L,
                LocalDate.of(2026, 7, 8),
                "AFTERNOON",
                "COMPOUND",
                "OPEN",
                18L,
                "Own Student",
                "REQUESTED",
                LocalDateTime.of(2026, 7, 6, 18, 15),
                "Pending own monitor"
        )));

        mockMvc.perform(get("/api/v1/classes/pending-enrollments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer monitor-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].enrollmentId").value(19))
                .andExpect(jsonPath("$[0].classSessionId").value(8))
                .andExpect(jsonPath("$[0].studentName").value("Own Student"));

        verify(classScheduleService).listPendingEnrollments(eq(7L), any());
    }

    @Test
    void enrollShouldRequireStudentRole() throws Exception {
        authenticate("monitor-token", principalWithRoles("ROLE_MONITOR"));

        mockMvc.perform(post("/api/v1/classes/5/enrollments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer monitor-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void enrollShouldAllowStudents() throws Exception {
        authenticate("student-token", principalWithRoles("ROLE_STUDENT"));

        mockMvc.perform(post("/api/v1/classes/5/enrollments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer student-token"))
                .andExpect(status().isOk());
    }

    @Test
    void confirmEnrollmentShouldAllowAdmins() throws Exception {
        authenticate("admin-token", principalWithRoles("ROLE_ADMIN"));

        mockMvc.perform(post("/api/v1/classes/5/enrollments/9/confirm")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token"))
                .andExpect(status().isOk());
    }

    @Test
    void confirmEnrollmentShouldReturnForbiddenForOtherMonitorClass() throws Exception {
        authenticate("monitor-token", principalWithRoles("ROLE_MONITOR"));
        when(classScheduleService.confirmEnrollment(eq(5L), eq(9L), eq(7L), any()))
                .thenThrow(new ClassScheduleAccessDeniedException());

        mockMvc.perform(post("/api/v1/classes/5/enrollments/9/confirm")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer monitor-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CLASS_FORBIDDEN"));

        verify(classScheduleService).confirmEnrollment(eq(5L), eq(9L), eq(7L), any());
    }

    @Test
    void cancelSessionShouldRejectStudents() throws Exception {
        authenticate("student-token", principalWithRoles("ROLE_STUDENT"));

        mockMvc.perform(post("/api/v1/classes/5/cancel")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer student-token")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "reason": "Motivo"
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void cancelSessionShouldAllowMonitors() throws Exception {
        LocalDate futureDate = LocalDate.now().plusDays(2);

        authenticate("monitor-token", principalWithRoles("ROLE_MONITOR"));
        when(classScheduleService.cancelSession(eq(7L), eq(7L), any(), any())).thenReturn(new ClassSessionSummaryResponse(
                7L,
                futureDate,
                "AFTERNOON",
                "RECURVE",
                "OLYMPIC",
                "CANCELLED",
                7L,
                "Monitor Member",
                "Intro class",
                "Motivo",
                LocalDateTime.of(2026, 7, 1, 12, 0),
                1,
                1,
                0,
                null,
                null,
                List.of()
        ));

        mockMvc.perform(post("/api/v1/classes/7/cancel")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer monitor-token")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "reason": "Motivo"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        verify(classScheduleService).cancelSession(eq(7L), eq(7L), any(), any());
    }

    private void authenticate(String token, AuthenticatedMemberPrincipal principal) {
        when(jwtTokenService.extractMemberId(token)).thenReturn(principal.memberId());
        when(memberAuthenticationService.loadActivePrincipal(principal.memberId()))
                .thenReturn(java.util.Optional.of(principal));
    }

    private AuthenticatedMemberPrincipal principalWithRoles(String... roles) {
        return new AuthenticatedMemberPrincipal(
                7L,
                "member@example.com",
                "ACTIVE",
                java.util.Arrays.stream(roles)
                        .map(SimpleGrantedAuthority::new)
                        .toList()
        );
    }
}
