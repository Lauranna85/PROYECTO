package com.club.archery.palmares.api.dto;

import jakarta.validation.constraints.Size;

public record PalmaresParticipationNoticeRequest(
        @Size(max = 1000, message = "Las notas deben tener como maximo 1000 caracteres.")
        String notes
) {
}
