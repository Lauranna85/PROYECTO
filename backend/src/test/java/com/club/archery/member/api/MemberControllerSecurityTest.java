package com.club.archery.member.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.club.archery.common.api.GlobalExceptionHandler;
import com.club.archery.member.api.dto.MemberProfileResponse;
import com.club.archery.member.api.dto.MemberDirectoryPageResponse;
import com.club.archery.member.application.AdminContactChangeService;
import com.club.archery.member.application.MemberService;
import com.club.archery.reservation.api.ReservationAuthorizationService;
import com.club.archery.security.AuthenticatedMemberPrincipal;
import com.club.archery.security.JwtAuthenticationFilter;
import com.club.archery.security.JwtTokenService;
import com.club.archery.security.MemberAuthenticationService;
import com.club.archery.security.RestAuthenticationEntryPoint;
import com.club.archery.security.SecurityConfig;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {MemberController.class, AdminMemberController.class, AdminProfileController.class})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class, GlobalExceptionHandler.class})
class MemberControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MemberService memberService;

    @MockBean
    private AdminContactChangeService adminContactChangeService;

    @MockBean
    private JwtTokenService jwtTokenService;

    @MockBean
    private MemberAuthenticationService memberAuthenticationService;

    @MockBean
    private ReservationAuthorizationService reservationAuthorizationService;

    @Test
    void getCurrentMemberShouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/members/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Se requiere autenticación para acceder a este recurso."));

        verifyNoInteractions(memberService);
    }

    @Test
    void getCurrentMemberShouldResolveAuthenticatedMemberFromJwt() throws Exception {
        when(jwtTokenService.extractMemberId("valid-token")).thenReturn(7L);
        when(memberAuthenticationService.loadActivePrincipal(7L)).thenReturn(java.util.Optional.of(principal()));
        when(memberService.getCurrentMember(7L)).thenReturn(memberProfileResponse());

        mockMvc.perform(get("/api/v1/members/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer valid-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_STUDENT"));

        verify(memberService).getCurrentMember(7L);
    }

    @Test
    void updateCurrentMemberShouldUseAuthenticatedSecurityContext() throws Exception {
        when(jwtTokenService.extractMemberId("valid-token")).thenReturn(7L);
        when(memberAuthenticationService.loadActivePrincipal(7L)).thenReturn(java.util.Optional.of(principal()));
        when(memberService.updateCurrentMember(org.mockito.ArgumentMatchers.eq(7L), org.mockito.ArgumentMatchers.any()))
                .thenReturn(memberProfileResponse());

        mockMvc.perform(put("/api/v1/members/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "Alice",
                                  "lastName": "Archer",
                                  "phone": "600123123",
                                  "bowType": "RECURVE",
                                  "bowCategory": "OLYMPIC",
                                  "competitionCategory": "U21"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.competitionCategory").value("U21"));

        verify(memberService).updateCurrentMember(org.mockito.ArgumentMatchers.eq(7L), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void getMemberByIdShouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/members/7"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Se requiere autenticación para acceder a este recurso."));

        verifyNoInteractions(memberService);
    }

    @Test
    void getMemberByIdShouldRejectNonAdminMembers() throws Exception {
        when(jwtTokenService.extractMemberId("student-token")).thenReturn(7L);
        when(memberAuthenticationService.loadActivePrincipal(7L)).thenReturn(java.util.Optional.of(principal()));

        mockMvc.perform(get("/api/v1/members/11")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer student-token"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(memberService);
    }

    @Test
    void getMemberByIdShouldAllowAdmins() throws Exception {
        when(jwtTokenService.extractMemberId("admin-token")).thenReturn(1L);
        when(memberAuthenticationService.loadActivePrincipal(1L)).thenReturn(java.util.Optional.of(adminPrincipal()));
        when(memberService.getMemberById(11L)).thenReturn(memberProfileResponse());

        mockMvc.perform(get("/api/v1/members/11")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7));

        verify(memberService).getMemberById(11L);
    }

    @Test
    void listMembersShouldAllowAdmins() throws Exception {
        when(jwtTokenService.extractMemberId("admin-token")).thenReturn(1L);
        when(memberAuthenticationService.loadActivePrincipal(1L)).thenReturn(java.util.Optional.of(adminPrincipal()));
        when(memberService.listMembers("alice", 1)).thenReturn(new MemberDirectoryPageResponse(List.of(memberProfileResponse()), true));

        mockMvc.perform(get("/api/v1/members")
                        .queryParam("q", "alice")
                        .queryParam("page", "1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(7))
                .andExpect(jsonPath("$.items[0].firstName").value("Alice"))
                .andExpect(jsonPath("$.hasMore").value(true));

        verify(memberService).listMembers("alice", 1);
    }

    @Test
    void getAdminMemberSummaryShouldAllowAdmins() throws Exception {
        when(jwtTokenService.extractMemberId("admin-token")).thenReturn(1L);
        when(memberAuthenticationService.loadActivePrincipal(1L)).thenReturn(java.util.Optional.of(adminPrincipal()));
        when(memberService.getAdminMemberDirectorySummary()).thenReturn(new com.club.archery.member.api.dto.AdminMemberDirectorySummaryResponse(18, 12, 3));

        mockMvc.perform(get("/api/v1/admin/members/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMembers").value(18))
                .andExpect(jsonPath("$.activeMembers").value(12))
                .andExpect(jsonPath("$.disabledMembers").value(3));

        verify(memberService).getAdminMemberDirectorySummary();
    }

    @Test
    void updateAdminMemberShouldAllowAdmins() throws Exception {
        when(jwtTokenService.extractMemberId("admin-token")).thenReturn(1L);
        when(memberAuthenticationService.loadActivePrincipal(1L)).thenReturn(java.util.Optional.of(adminPrincipal()));
        when(memberService.updateMemberAsAdmin(org.mockito.ArgumentMatchers.eq(11L), org.mockito.ArgumentMatchers.any()))
                .thenReturn(memberProfileResponse());

        mockMvc.perform(put("/api/v1/admin/members/11")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "Alice",
                                  "lastName": "Archer",
                                  "email": "alice@example.com",
                                  "phone": "600123123",
                                  "dni": "12345678A",
                                  "birthDate": "2000-01-01",
                                  "licenseNumber": "LIC-9",
                                  "licenseExpiryDate": "2030-06-01",
                                  "memberType": "STUDENT",
                                  "accountStatus": "ACTIVE",
                                  "bowType": "RECURVE",
                                  "bowCategory": "OLYMPIC",
                                  "competitionCategory": "U21"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7));

        verify(memberService).updateMemberAsAdmin(org.mockito.ArgumentMatchers.eq(11L), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void updateAdminMemberShouldAllowDisabledStatusInGenericEditFlow() throws Exception {
        when(jwtTokenService.extractMemberId("admin-token")).thenReturn(1L);
        when(memberAuthenticationService.loadActivePrincipal(1L)).thenReturn(java.util.Optional.of(adminPrincipal()));
        when(memberService.updateMemberAsAdmin(org.mockito.ArgumentMatchers.eq(11L), org.mockito.ArgumentMatchers.any()))
                .thenReturn(memberProfileResponse());

        mockMvc.perform(put("/api/v1/admin/members/11")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "Alice",
                                  "lastName": "Archer",
                                  "email": "alice@example.com",
                                  "phone": "600123123",
                                  "dni": "12345678A",
                                  "birthDate": "2000-01-01",
                                  "licenseNumber": "LIC-9",
                                  "licenseExpiryDate": "2030-06-01",
                                  "memberType": "STUDENT",
                                  "accountStatus": "DISABLED",
                                  "bowType": "RECURVE",
                                  "bowCategory": "OLYMPIC",
                                  "competitionCategory": "U21"
                                 }
                                 """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7));

        verify(memberService).updateMemberAsAdmin(org.mockito.ArgumentMatchers.eq(11L), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void updateAdminMemberShouldSurfaceConflictWhenAdminContactChangeBypassesVerificationFlow() throws Exception {
        when(jwtTokenService.extractMemberId("admin-token")).thenReturn(1L);
        when(memberAuthenticationService.loadActivePrincipal(1L)).thenReturn(java.util.Optional.of(adminPrincipal()));
        when(memberService.updateMemberAsAdmin(org.mockito.ArgumentMatchers.eq(11L), org.mockito.ArgumentMatchers.any()))
                .thenThrow(new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.CONFLICT,
                        "Los cambios de correo o teléfono de administradores deben confirmarse desde el flujo de verificación dedicado."
                ));

        mockMvc.perform(put("/api/v1/admin/members/11")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "Admin",
                                  "lastName": "Principal",
                                  "email": "admin.updated@example.com",
                                  "phone": "699888777",
                                  "dni": "12345678A",
                                  "birthDate": "2000-01-01",
                                  "licenseNumber": "LIC-9",
                                  "licenseExpiryDate": "2030-06-01",
                                  "memberType": "STUDENT",
                                  "accountStatus": "ACTIVE",
                                  "bowType": "RECURVE",
                                  "bowCategory": "OLYMPIC",
                                  "competitionCategory": "U21"
                                }
                                """))
                .andExpect(status().isConflict());

        verify(memberService).updateMemberAsAdmin(org.mockito.ArgumentMatchers.eq(11L), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void deleteAdminMemberShouldAllowAdmins() throws Exception {
        when(jwtTokenService.extractMemberId("admin-token")).thenReturn(1L);
        when(memberAuthenticationService.loadActivePrincipal(1L)).thenReturn(java.util.Optional.of(adminPrincipal()));
        when(memberService.disableMemberAsAdmin(11L, 1L))
                .thenReturn(new com.club.archery.member.api.dto.AdminMemberActionResponse(11L, "DISABLED", "Removed."));

        mockMvc.perform(delete("/api/v1/admin/members/11")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").value(11))
                .andExpect(jsonPath("$.accountStatus").value("DISABLED"));

        verify(memberService).disableMemberAsAdmin(11L, 1L);
    }

    @Test
    void requestAdminContactChangeShouldAllowAdmins() throws Exception {
        when(jwtTokenService.extractMemberId("admin-token")).thenReturn(1L);
        when(memberAuthenticationService.loadActivePrincipal(1L)).thenReturn(java.util.Optional.of(adminPrincipal()));
        when(adminContactChangeService.requestContactChange(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new com.club.archery.member.api.dto.AdminContactChangeRequestResponse(
                        "LOG_ONLY",
                        "a***n@example.com",
                        java.time.LocalDateTime.of(2026, 7, 2, 12, 10),
                        "Código guardado en los registros del servidor."
                ));

        mockMvc.perform(post("/api/v1/admin/profile/contact-change/request")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "admin.updated@example.com",
                                  "phone": "699888777"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deliveryMode").value("LOG_ONLY"));
    }

    @Test
    void requestAdminContactChangeShouldRejectNonAdmins() throws Exception {
        when(jwtTokenService.extractMemberId("student-token")).thenReturn(7L);
        when(memberAuthenticationService.loadActivePrincipal(7L)).thenReturn(java.util.Optional.of(principal()));

        mockMvc.perform(post("/api/v1/admin/profile/contact-change/request")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer student-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "admin.updated@example.com",
                                  "phone": "699888777"
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void confirmAdminContactChangeShouldAllowAdmins() throws Exception {
        when(jwtTokenService.extractMemberId("admin-token")).thenReturn(1L);
        when(memberAuthenticationService.loadActivePrincipal(1L)).thenReturn(java.util.Optional.of(adminPrincipal()));
        when(adminContactChangeService.confirmContactChange(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new com.club.archery.member.api.dto.AdminContactChangeConfirmResponse(
                        new MemberProfileResponse(
                                1L,
                                "Admin",
                                "Principal",
                                "admin.updated@example.com",
                                "699888777",
                                null,
                                null,
                                null,
                                null,
                                "ACTIVE",
                                "STUDENT",
                                null,
                                null,
                                null,
                                Set.of("ROLE_ADMIN")
                        ),
                        "El cambio de contacto del administrador se aplicó correctamente."
                ));

        mockMvc.perform(post("/api/v1/admin/profile/contact-change/confirm")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "123456"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.member.email").value("admin.updated@example.com"))
                .andExpect(jsonPath("$.message").value("El cambio de contacto del administrador se aplicó correctamente."));

        verify(adminContactChangeService).confirmContactChange(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void confirmAdminContactChangeShouldMapInvalidCodeToBadRequest() throws Exception {
        when(jwtTokenService.extractMemberId("admin-token")).thenReturn(1L);
        when(memberAuthenticationService.loadActivePrincipal(1L)).thenReturn(java.util.Optional.of(adminPrincipal()));
        when(adminContactChangeService.confirmContactChange(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.any()))
                .thenThrow(new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.BAD_REQUEST,
                        "El código de verificación no es válido."
                ));

        mockMvc.perform(post("/api/v1/admin/profile/contact-change/confirm")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "999999"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El código de verificación no es válido."));

        verify(adminContactChangeService).confirmContactChange(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void confirmAdminContactChangeShouldMapExpiredCodeToConflict() throws Exception {
        when(jwtTokenService.extractMemberId("admin-token")).thenReturn(1L);
        when(memberAuthenticationService.loadActivePrincipal(1L)).thenReturn(java.util.Optional.of(adminPrincipal()));
        when(adminContactChangeService.confirmContactChange(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.any()))
                .thenThrow(new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.CONFLICT,
                        "El código de verificación ha caducado. Solicita uno nuevo para continuar."
                ));

        mockMvc.perform(post("/api/v1/admin/profile/contact-change/confirm")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "123456"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("El código de verificación ha caducado. Solicita uno nuevo para continuar."));

        verify(adminContactChangeService).confirmContactChange(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void confirmAdminContactChangeShouldRejectNonAdmins() throws Exception {
        when(jwtTokenService.extractMemberId("student-token")).thenReturn(7L);
        when(memberAuthenticationService.loadActivePrincipal(7L)).thenReturn(java.util.Optional.of(principal()));

        mockMvc.perform(post("/api/v1/admin/profile/contact-change/confirm")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer student-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "123456"
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    private AuthenticatedMemberPrincipal principal() {
        return new AuthenticatedMemberPrincipal(
                7L,
                "alice@example.com",
                "ACTIVE",
                List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))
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

    private MemberProfileResponse memberProfileResponse() {
        return new MemberProfileResponse(
                7L,
                "Alice",
                "Archer",
                "alice@example.com",
                "600123123",
                LocalDate.of(2000, 1, 1),
                "12345678A",
                "LIC-9",
                LocalDate.of(2030, 6, 1),
                "ACTIVE",
                "STUDENT",
                "RECURVE",
                "OLYMPIC",
                "U21",
                Set.of("ROLE_STUDENT")
        );
    }
}
