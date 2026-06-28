package com.club.archery.championship.api.dto;

import jakarta.validation.constraints.Size;

public record ChampionshipParticipationNoticeRequest(
        @Size(max = 1000, message = "Las notas deben tener como maximo 1000 caracteres.")
        String notes
) {
}
