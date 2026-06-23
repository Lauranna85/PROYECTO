package com.club.archery.championship.api.dto;

import java.time.LocalDate;

public record ChampionshipSummaryResponse(
        Long id,
        String name,
        String modality,
        String environmentType,
        String location,
        LocalDate startDate,
        LocalDate endDate,
        boolean active
) {
}
