package com.club.archery.classschedule.api.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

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
        String cancellationReason,
        LocalDateTime cancelledAt,
        long requestedEnrollments,
        long confirmedEnrollments,
        long rejectedEnrollments,
        Long currentUserEnrollmentId,
        String currentUserEnrollmentStatus,
        List<ClassSessionStudentEnrollmentResponse> studentEnrollments
) {
}
