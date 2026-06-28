package com.club.archery.reservation.api;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.club.archery.common.api.GlobalExceptionHandler;
import com.club.archery.reservation.api.dto.ReservationAvailabilityResponse;
import com.club.archery.reservation.api.dto.ReservationResponse;
import com.club.archery.reservation.api.dto.TargetAvailabilityResponse;
import com.club.archery.reservation.application.ReservationService;
import com.club.archery.reservation.domain.TargetReservation;
import com.club.archery.reservation.infrastructure.TargetReservationRepository;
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

@WebMvcTest(controllers = ReservationController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class,
        GlobalExceptionHandler.class,
        ReservationAuthorizationService.class
})
class ReservationControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ReservationService reservationService;

    @MockBean
    private JwtTokenService jwtTokenService;

    @MockBean
    private MemberAuthenticationService memberAuthenticationService;

    @MockBean
    private TargetReservationRepository targetReservationRepository;

    @Test
    void availabilityShouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/reservations/availability"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(reservationService);
    }

    @Test
    void availabilityShouldAllowAuthenticatedMembers() throws Exception {
        LocalDate futureDate = LocalDate.now().plusDays(1);

        authenticate("member-token", principalWithRoles(7L, "ROLE_STUDENT"));
        when(reservationService.getAvailability(futureDate, null)).thenReturn(List.of(new ReservationAvailabilityResponse(
                futureDate,
                "MORNING",
                4,
                0,
                4,
                List.of(new TargetAvailabilityResponse(1L, "TARGET-1", "Target 1", true, null, null))
        )));

        mockMvc.perform(get("/api/v1/reservations/availability")
                        .param("date", futureDate.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer member-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].availableCount").value(4));
    }

    @Test
    void pendingReservationsShouldRejectStudents() throws Exception {
        authenticate("student-token", principalWithRoles(7L, "ROLE_STUDENT"));

        mockMvc.perform(get("/api/v1/reservations/pending")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer student-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void pendingReservationsShouldAllowMonitors() throws Exception {
        authenticate("monitor-token", principalWithRoles(8L, "ROLE_MONITOR"));
        when(reservationService.getPendingReservations()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/reservations/pending")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer monitor-token"))
                .andExpect(status().isOk());
    }

    @Test
    void approveReservationShouldRejectStudents() throws Exception {
        authenticate("student-token", principalWithRoles(7L, "ROLE_STUDENT"));

        mockMvc.perform(post("/api/v1/reservations/4/approve")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer student-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void cancelReservationShouldAllowOwners() throws Exception {
        AuthenticatedMemberPrincipal owner = principalWithRoles(7L, "ROLE_STUDENT");
        authenticate("owner-token", owner);
        when(targetReservationRepository.findById(4L)).thenReturn(java.util.Optional.of(reservationOwnedBy(7L)));
        when(reservationService.cancelReservation(4L, 7L, List.of("ROLE_STUDENT"))).thenReturn(responseFor(4L, 7L));

        mockMvc.perform(post("/api/v1/reservations/4/cancel")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer owner-token"))
                .andExpect(status().isOk());
    }

    @Test
    void cancelReservationShouldRejectNonOwnersWithoutElevatedRole() throws Exception {
        AuthenticatedMemberPrincipal member = principalWithRoles(7L, "ROLE_STUDENT");
        authenticate("member-token", member);
        when(targetReservationRepository.findById(4L)).thenReturn(java.util.Optional.of(reservationOwnedBy(9L)));

        mockMvc.perform(post("/api/v1/reservations/4/cancel")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer member-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void cancelReservationShouldAllowAdminsWithoutOwnership() throws Exception {
        authenticate("admin-token", principalWithRoles(1L, "ROLE_ADMIN"));
        when(reservationService.cancelReservation(4L, 1L, List.of("ROLE_ADMIN"))).thenReturn(responseFor(4L, 9L));

        mockMvc.perform(post("/api/v1/reservations/4/cancel")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token"))
                .andExpect(status().isOk());
    }

    private TargetReservation reservationOwnedBy(Long memberId) {
        TargetReservation reservation = new TargetReservation();
        reservation.setId(4L);
        reservation.setMemberId(memberId);
        return reservation;
    }

    private void authenticate(String token, AuthenticatedMemberPrincipal principal) {
        when(jwtTokenService.extractMemberId(token)).thenReturn(principal.memberId());
        when(memberAuthenticationService.loadActivePrincipal(principal.memberId()))
                .thenReturn(java.util.Optional.of(principal));
    }

    private ReservationResponse responseFor(Long reservationId, Long memberId) {
        return new ReservationResponse(
                reservationId,
                memberId,
                1L,
                "TARGET-1",
                LocalDate.of(2026, 6, 24),
                "MORNING",
                "CANCELLED",
                "STUDENT_REQUEST",
                null,
                null,
                null,
                LocalDateTime.of(2026, 6, 21, 12, 0),
                LocalDateTime.of(2026, 6, 21, 12, 5)
        );
    }

    private AuthenticatedMemberPrincipal principalWithRoles(Long memberId, String... roles) {
        return new AuthenticatedMemberPrincipal(
                memberId,
                "member@example.com",
                "ACTIVE",
                java.util.Arrays.stream(roles)
                        .map(SimpleGrantedAuthority::new)
                        .toList()
        );
    }
}
