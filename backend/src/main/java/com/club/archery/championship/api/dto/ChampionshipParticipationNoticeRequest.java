package com.club.archery.championship.api.dto;

import jakarta.validation.constraints.Size;

public record ChampionshipParticipationNoticeRequest(
        @Size(max = 1000, message = "Notes must be at most 1000 characters.")
        String notes
) {
}
