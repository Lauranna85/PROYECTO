package com.club.archery.championship.api.dto;

import java.time.LocalDate;

public record AdminChampionshipResponse(
        Long id,
        String name,
        String modality,
        String environmentType,
        String location,
        LocalDate startDate,
        LocalDate endDate,
        String sourceType,
        String externalUrl,
        boolean active
) {
}
