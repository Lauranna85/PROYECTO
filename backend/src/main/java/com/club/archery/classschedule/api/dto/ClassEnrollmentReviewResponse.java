package com.club.archery.classschedule.api.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ClassEnrollmentReviewResponse(
        Long enrollmentId,
        Long classSessionId,
        LocalDate classDate,
        String timeSlot,
        String bowType,
        String bowCategory,
        Long studentMemberId,
        String studentName,
        String status,
        LocalDateTime requestedAt,
        String notes
) {
}
