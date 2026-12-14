package com.club.archery.auth.api.dto;

import jakarta.validation.constraints.NotBlank;

public record RefreshTokenRequest(@NotBlank(message = "El token de renovación es obligatorio.") String refreshToken) {
}
