package com.club.archery.classschedule.api.dto;

public record AdminClassDeletionResponse(
        Long classSessionId,
        long deletedEnrollments,
        String message
) {
}
