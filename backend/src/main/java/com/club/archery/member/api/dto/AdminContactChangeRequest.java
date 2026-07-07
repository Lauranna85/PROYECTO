package com.club.archery.member.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record AdminContactChangeRequest(
        @Email(message = "El correo electronico debe tener un formato valido.")
        @NotBlank(message = "El correo electronico es obligatorio.")
        String email,
        @NotBlank(message = "El telefono es obligatorio.")
        String phone
) {
}
