package com.club.archery.classschedule.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CancelClassSessionRequest(
        @NotBlank(message = "El motivo de cancelacion es obligatorio.")
        @Size(max = 1000, message = "El motivo de cancelacion no puede superar los 1000 caracteres.")
        String reason
) {
}
