package com.club.archery.reservation.api.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record AdminReservationSummaryResponse(
        Long reservationId,
        Long memberId,
        String memberFullName,
        Long targetId,
        String targetCode,
        LocalDate reservationDate,
        String timeSlot,
        String status,
        String requestType,
        Long approvedByMonitorId,
        LocalDateTime approvedAt,
        String notes,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
