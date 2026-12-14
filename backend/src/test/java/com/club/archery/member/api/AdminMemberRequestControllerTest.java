package com.club.archery.member.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.club.archery.common.api.GlobalExceptionHandler;
import com.club.archery.member.api.dto.MemberRequestDecisionResponse;
import com.club.archery.member.api.dto.PendingMemberRequestResponse;
import com.club.archery.member.application.MemberService;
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
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = AdminMemberRequestController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class, GlobalExceptionHandler.class})
class AdminMemberRequestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MemberService memberService;

    @MockBean
    private JwtTokenService jwtTokenService;

    @MockBean
    private MemberAuthenticationService memberAuthenticationService;

    @MockBean
    private ReservationAuthorizationService reservationAuthorizationService;

    @Test
    void listPendingMemberRequestsShouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/admin/member-requests/pending"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Se requiere autenticación para acceder a este recurso."));

        verifyNoInteractions(memberService);
    }

    @Test
    void listPendingMemberRequestsShouldRejectNonAdminMembers() throws Exception {
        when(jwtTokenService.extractMemberId("student-token")).thenReturn(7L);
        when(memberAuthenticationService.loadActivePrincipal(7L)).thenReturn(java.util.Optional.of(studentPrincipal()));

        mockMvc.perform(get("/api/v1/admin/member-requests/pending")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer student-token"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(memberService);
    }

    @Test
    void listPendingMemberRequestsShouldAllowAdmins() throws Exception {
        when(memberService.getPendingMemberRequests()).thenReturn(List.of(new PendingMemberRequestResponse(
                7L,
                "Alice",
                "Archer",
                "alice@example.com",
                "600123123",
                "12345678A",
                LocalDate.of(2000, 1, 1),
                "LIC-9",
                LocalDate.of(2030, 6, 1),
                "STUDENT",
                "PENDING_APPROVAL",
                Set.of("ROLE_STUDENT"),
                LocalDateTime.of(2026, 6, 20, 10, 30)
        )));
        when(jwtTokenService.extractMemberId("admin-token")).thenReturn(1L);
        when(memberAuthenticationService.loadActivePrincipal(1L)).thenReturn(java.util.Optional.of(adminPrincipal()));

        mockMvc.perform(get("/api/v1/admin/member-requests/pending")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].email").value("alice@example.com"))
                .andExpect(jsonPath("$[0].accountStatus").value("PENDING_APPROVAL"));

        verify(memberService).getPendingMemberRequests();
    }

    @Test
    void approveMemberRequestShouldRequireAdminAuthority() throws Exception {
        when(jwtTokenService.extractMemberId("student-token")).thenReturn(7L);
        when(memberAuthenticationService.loadActivePrincipal(7L)).thenReturn(java.util.Optional.of(studentPrincipal()));

        mockMvc.perform(post("/api/v1/admin/member-requests/7/approve")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer student-token"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(memberService);
    }

    @Test
    void approveMemberRequestShouldAllowAdmins() throws Exception {
        when(memberService.approveMemberRequest(7L)).thenReturn(new MemberRequestDecisionResponse(
                7L,
                "Jordan",
                "Applicant",
                "ACTIVE",
                "STUDENT",
                Set.of("ROLE_STUDENT"),
                LocalDateTime.of(2026, 6, 20, 11, 0),
                "Solicitud de registro aprobada correctamente."
        ));
        when(jwtTokenService.extractMemberId("admin-token")).thenReturn(1L);
        when(memberAuthenticationService.loadActivePrincipal(1L)).thenReturn(java.util.Optional.of(adminPrincipal()));

        mockMvc.perform(post("/api/v1/admin/member-requests/7/approve")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").value(7))
                .andExpect(jsonPath("$.accountStatus").value("ACTIVE"))
                .andExpect(jsonPath("$.message").value("Solicitud de registro aprobada correctamente."));

        verify(memberService).approveMemberRequest(7L);
    }

    @Test
    void rejectMemberRequestShouldAllowAdmins() throws Exception {
        when(memberService.rejectMemberRequest(7L)).thenReturn(new MemberRequestDecisionResponse(
                7L,
                "Jordan",
                "Applicant",
                "REJECTED",
                "STUDENT",
                Set.of("ROLE_STUDENT"),
                null,
                "Solicitud de registro rechazada correctamente."
        ));
        when(jwtTokenService.extractMemberId("admin-token")).thenReturn(1L);
        when(memberAuthenticationService.loadActivePrincipal(1L)).thenReturn(java.util.Optional.of(adminPrincipal()));

        mockMvc.perform(post("/api/v1/admin/member-requests/7/reject")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").value(7))
                .andExpect(jsonPath("$.accountStatus").value("REJECTED"))
                .andExpect(jsonPath("$.message").value("Solicitud de registro rechazada correctamente."));

        verify(memberService).rejectMemberRequest(7L);
    }

    private AuthenticatedMemberPrincipal studentPrincipal() {
        return new AuthenticatedMemberPrincipal(
                7L,
                "alice@example.com",
                "ACTIVE",
                List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_STUDENT"))
        );
    }

    private AuthenticatedMemberPrincipal adminPrincipal() {
        return new AuthenticatedMemberPrincipal(
                1L,
                "admin@example.com",
                "ACTIVE",
                List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN"))
        );
    }
}
