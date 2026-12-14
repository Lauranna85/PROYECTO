package com.club.archery.palmares.api.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record UpsertPalmaresResultRequest(
        @Positive(message = "La posición en la clasificación debe ser mayor que cero.")
        Integer rankingPosition,
        @PositiveOrZero(message = "La puntuación debe ser cero o mayor.")
        Integer score,
        boolean wonChampionship,
        @Size(max = 1000, message = "Las notas deben tener como máximo 1000 caracteres.")
        String notes
) {
}
