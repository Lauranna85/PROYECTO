package com.club.archery.championship.api.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record UpsertChampionshipResultRequest(
        @Positive(message = "La posicion en el ranking debe ser mayor que cero.")
        Integer rankingPosition,
        @PositiveOrZero(message = "La puntuacion debe ser cero o mayor.")
        Integer score,
        boolean wonChampionship,
        @Size(max = 1000, message = "Las notas deben tener como maximo 1000 caracteres.")
        String notes
) {
}
