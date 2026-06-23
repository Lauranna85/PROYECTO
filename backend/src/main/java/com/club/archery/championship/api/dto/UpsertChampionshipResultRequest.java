package com.club.archery.championship.api.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record UpsertChampionshipResultRequest(
        @Positive(message = "Ranking position must be greater than zero.")
        Integer rankingPosition,
        @PositiveOrZero(message = "Score must be zero or greater.")
        Integer score,
        boolean wonChampionship,
        @Size(max = 1000, message = "Notes must be at most 1000 characters.")
        String notes
) {
}
