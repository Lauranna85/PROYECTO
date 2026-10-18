package com.club.archery.palmares.api.dto;

import java.time.LocalDate;

public record PalmaresSummaryResponse(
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
