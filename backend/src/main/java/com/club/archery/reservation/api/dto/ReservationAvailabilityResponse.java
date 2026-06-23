package com.club.archery.reservation.api.dto;

import java.time.LocalDate;
import java.util.List;

public record ReservationAvailabilityResponse(
        LocalDate reservationDate,
        String timeSlot,
        int totalTargets,
        int reservedCount,
        int availableCount,
        List<TargetAvailabilityResponse> targets
) {
}
