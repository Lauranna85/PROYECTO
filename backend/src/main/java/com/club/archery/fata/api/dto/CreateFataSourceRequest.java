package com.club.archery.fata.api.dto;

import com.club.archery.fata.domain.FataCompetitionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateFataSourceRequest(
        @NotBlank(message = "El nombre de la fuente FATA es obligatorio.")
        @Size(max = 150, message = "El nombre de la fuente FATA debe tener como máximo 150 caracteres.")
        String name,
        @NotBlank(message = "La temporada de la fuente FATA es obligatoria.")
        @Size(max = 64, message = "La temporada de la fuente FATA debe tener como máximo 64 caracteres.")
        String seasonLabel,
        @NotNull(message = "El tipo de competición FATA es obligatorio.")
        FataCompetitionType competitionType,
        @NotBlank(message = "La URL de la fuente FATA es obligatoria.")
        @Size(max = 512, message = "La URL de la fuente FATA debe tener como máximo 512 caracteres.")
        String sourceUrl,
        boolean active
) {
}
