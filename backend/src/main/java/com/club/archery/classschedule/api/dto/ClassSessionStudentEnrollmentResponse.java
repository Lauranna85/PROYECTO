package com.club.archery.classschedule.api.dto;

public record ClassSessionStudentEnrollmentResponse(
        Long enrollmentId,
        Long studentMemberId,
        String studentName,
        String status
) {
}
