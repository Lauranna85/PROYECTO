package com.club.archery.member.api.dto;

import jakarta.validation.constraints.NotBlank;

public record AdminContactChangeConfirmRequest(
        @NotBlank(message = "El codigo de verificacion es obligatorio.") String code
) {
}
