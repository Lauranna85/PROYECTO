package com.club.archery.reservation.api;

import com.club.archery.reservation.api.dto.AdminReservationSummaryResponse;
import com.club.archery.reservation.application.ReservationService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/reservations")
public class AdminReservationController {

    private final ReservationService reservationService;

    public AdminReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping
    public List<AdminReservationSummaryResponse> listReservations() {
        return reservationService.getAdminReservationOverview();
    }
}
