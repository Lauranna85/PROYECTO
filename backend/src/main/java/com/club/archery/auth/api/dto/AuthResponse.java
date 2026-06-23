package com.club.archery.auth.api.dto;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn,
        String accountStatus,
        String message
) {
}
