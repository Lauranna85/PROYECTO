package com.club.archery.palmares.api.dto;

import java.time.LocalDate;

public record AdminPalmaresResponse(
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
