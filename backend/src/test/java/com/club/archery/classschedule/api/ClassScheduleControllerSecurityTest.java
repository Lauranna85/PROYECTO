package com.club.archery.classschedule.api;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.club.archery.classschedule.application.ClassScheduleService;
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
        when(classScheduleService.listSessions()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/classes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer member-token"))
                .andExpect(status().isOk());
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
        authenticate("monitor-token", principalWithRoles("ROLE_MONITOR"));

        mockMvc.perform(post("/api/v1/classes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer monitor-token"))
                .andExpect(status().isOk());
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
