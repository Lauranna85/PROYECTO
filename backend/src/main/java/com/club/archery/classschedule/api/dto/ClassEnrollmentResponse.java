package com.club.archery.classschedule.api.dto;

import java.time.LocalDateTime;

public record ClassEnrollmentResponse(
        Long enrollmentId,
        Long classSessionId,
        Long studentMemberId,
        String studentName,
        String status,
        Long reviewedByMonitorId,
        LocalDateTime reviewedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
