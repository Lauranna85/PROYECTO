package com.club.archery.reservation.api;

import com.club.archery.classschedule.domain.TimeSlot;
import com.club.archery.reservation.api.dto.CreateReservationRequest;
import com.club.archery.reservation.api.dto.PendingReservationResponse;
import com.club.archery.reservation.api.dto.ReservationAvailabilityResponse;
import com.club.archery.reservation.api.dto.ReservationResponse;
import com.club.archery.reservation.application.ReservationService;
import com.club.archery.security.AuthenticatedMemberPrincipal;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping("/availability")
    public List<ReservationAvailabilityResponse> getAvailability(
            @RequestParam LocalDate date,
            @RequestParam(required = false) TimeSlot timeSlot
    ) {
        return reservationService.getAvailability(date, timeSlot);
    }

    @GetMapping("/pending")
    public List<PendingReservationResponse> getPendingReservations() {
        return reservationService.getPendingReservations();
    }

    @PostMapping
    public ReservationResponse createReservation(
            @AuthenticationPrincipal AuthenticatedMemberPrincipal principal,
            @Valid @RequestBody CreateReservationRequest request
    ) {
        return reservationService.createReservation(principal.memberId(), authoritiesOf(principal), request);
    }

    @PostMapping("/{id}/approve")
    public ReservationResponse approveReservation(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedMemberPrincipal principal
    ) {
        return reservationService.approveReservation(id, principal.memberId(), authoritiesOf(principal));
    }

    @PostMapping("/{id}/reject")
    public ReservationResponse rejectReservation(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedMemberPrincipal principal
    ) {
        return reservationService.rejectReservation(id, principal.memberId(), authoritiesOf(principal));
    }

    @PostMapping("/{id}/cancel")
    public ReservationResponse cancelReservation(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedMemberPrincipal principal
    ) {
        return reservationService.cancelReservation(id, principal.memberId(), authoritiesOf(principal));
    }

    private List<String> authoritiesOf(AuthenticatedMemberPrincipal principal) {
        return principal.getAuthorities().stream()
                .map(grantedAuthority -> grantedAuthority.getAuthority())
                .toList();
    }
}
