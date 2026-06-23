package com.club.archery.championship.api.dto;

import com.club.archery.championship.domain.ChampionshipEnvironmentType;
import com.club.archery.championship.domain.ChampionshipModality;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CreateChampionshipRequest(
        @NotBlank(message = "Championship name is required.")
        @Size(max = 150, message = "Championship name must be at most 150 characters.")
        String name,
        @NotNull(message = "Championship modality is required.")
        ChampionshipModality modality,
        @NotNull(message = "Championship environment type is required.")
        ChampionshipEnvironmentType environmentType,
        @NotBlank(message = "Championship location is required.")
        @Size(max = 150, message = "Championship location must be at most 150 characters.")
        String location,
        @NotNull(message = "Championship start date is required.")
        LocalDate startDate,
        @NotNull(message = "Championship end date is required.")
        LocalDate endDate,
        @Size(max = 512, message = "External URL must be at most 512 characters.")
        String externalUrl,
        boolean active
) {
}
