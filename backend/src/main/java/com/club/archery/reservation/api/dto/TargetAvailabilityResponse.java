package com.club.archery.reservation.api.dto;

public record TargetAvailabilityResponse(
        Long targetId,
        String targetCode,
        String targetName,
        boolean available,
        Long reservationId,
        String reservationStatus
) {
}
