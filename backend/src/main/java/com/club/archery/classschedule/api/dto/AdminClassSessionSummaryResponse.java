package com.club.archery.classschedule.api.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record AdminClassSessionSummaryResponse(
        Long id,
        LocalDate classDate,
        String timeSlot,
        String bowType,
        String bowCategory,
        String status,
        Long createdByMonitorId,
        String createdByMonitorName,
        String notes,
        String cancellationReason,
        LocalDateTime cancelledAt,
        long requestedEnrollments,
        long confirmedEnrollments,
        long rejectedEnrollments,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
