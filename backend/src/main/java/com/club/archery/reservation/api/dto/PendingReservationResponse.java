package com.club.archery.reservation.api.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record PendingReservationResponse(
        Long reservationId,
        Long memberId,
        Long targetId,
        String targetCode,
        LocalDate reservationDate,
        String timeSlot,
        String requestType,
        String notes,
        LocalDateTime createdAt
) {
}
