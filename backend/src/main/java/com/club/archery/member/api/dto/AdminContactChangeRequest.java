package com.club.archery.member.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record AdminContactChangeRequest(
        @Email(message = "El correo electrónico debe tener un formato válido.")
        @NotBlank(message = "El correo electrónico es obligatorio.")
        String email,
        @NotBlank(message = "El teléfono es obligatorio.")
        String phone
) {
}
