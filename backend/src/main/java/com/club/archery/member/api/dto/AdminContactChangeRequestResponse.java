package com.club.archery.member.api.dto;

import java.time.LocalDateTime;

public record AdminContactChangeRequestResponse(
        String deliveryMode,
        String destinationEmail,
        LocalDateTime expiresAt,
        String message
) {
}
