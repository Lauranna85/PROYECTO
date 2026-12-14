package com.club.archery.palmares.api.dto;

import com.club.archery.palmares.domain.ChampionshipEnvironmentType;
import com.club.archery.palmares.domain.ChampionshipModality;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CreatePalmaresRequest(
        @NotBlank(message = "El nombre del campeonato es obligatorio.")
        @Size(max = 150, message = "El nombre del campeonato debe tener como máximo 150 caracteres.")
        String name,
        @NotNull(message = "La modalidad del campeonato es obligatoria.")
        ChampionshipModality modality,
        @NotNull(message = "El tipo de entorno del campeonato es obligatorio.")
        ChampionshipEnvironmentType environmentType,
        @NotBlank(message = "La ubicación del campeonato es obligatoria.")
        @Size(max = 150, message = "La ubicación del campeonato debe tener como máximo 150 caracteres.")
        String location,
        @NotNull(message = "La fecha de inicio del campeonato es obligatoria.")
        LocalDate startDate,
        @NotNull(message = "La fecha de finalización del campeonato es obligatoria.")
        LocalDate endDate,
        @Size(max = 512, message = "La URL externa debe tener como máximo 512 caracteres.")
        String externalUrl,
        boolean active
) {
}
