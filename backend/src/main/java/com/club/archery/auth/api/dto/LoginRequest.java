package com.club.archery.auth.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @Email(message = "El correo electronico debe tener un formato valido.")
        @NotBlank(message = "El correo electronico es obligatorio.") String email,
        @NotBlank(message = "La contrasena es obligatoria.") String password
) {
}
