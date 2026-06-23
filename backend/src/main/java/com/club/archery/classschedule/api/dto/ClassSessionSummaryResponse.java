package com.club.archery.classschedule.api.dto;

import java.time.LocalDate;

public record ClassSessionSummaryResponse(
        Long id,
        LocalDate classDate,
        String timeSlot,
        String bowType,
        String bowCategory,
        String status,
        Long createdByMonitorId,
        String createdByMonitorName,
        String notes,
        long requestedEnrollments,
        long confirmedEnrollments,
        long rejectedEnrollments,
        Long currentUserEnrollmentId,
        String currentUserEnrollmentStatus
) {
}
