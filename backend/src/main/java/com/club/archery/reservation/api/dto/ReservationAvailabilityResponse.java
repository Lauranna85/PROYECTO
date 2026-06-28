package com.club.archery.reservation.api.dto;

import java.time.LocalDate;
public record ReservationAvailabilityResponse(
        LocalDate reservationDate,
        String timeSlot,
        int totalTargets,
        int reservedCount,
        int availableCount,
        boolean hasCapacity
) {
}
