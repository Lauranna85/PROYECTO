package com.club.archery.reservation.api.dto;

import java.time.LocalDate;

public record ReservationSummaryResponse(
        Long id,
        String targetCode,
        LocalDate reservationDate,
        String timeSlot,
        String status
) {
}
