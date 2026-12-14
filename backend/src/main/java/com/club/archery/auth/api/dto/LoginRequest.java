package com.club.archery.auth.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @Email(message = "El correo electrónico debe tener un formato válido.")
        @NotBlank(message = "El correo electrónico es obligatorio.") String email,
        @NotBlank(message = "La contraseña es obligatoria.") String password
) {
}
