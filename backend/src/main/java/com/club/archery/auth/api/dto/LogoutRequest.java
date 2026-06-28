package com.club.archery.auth.api.dto;

import jakarta.validation.constraints.NotBlank;

public record LogoutRequest(@NotBlank(message = "El token de actualizacion es obligatorio.") String refreshToken) {
}
