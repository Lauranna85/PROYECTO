package com.club.archery.fata.api.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateFataSourceActivationRequest(
        @NotNull(message = "El estado de activación es obligatorio.") Boolean active
) {
}
