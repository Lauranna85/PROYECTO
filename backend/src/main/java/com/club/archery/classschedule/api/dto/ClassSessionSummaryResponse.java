package com.club.archery.classschedule.api.dto;

import java.time.LocalDate;

public record ClassSessionSummaryResponse(
        Long id,
        LocalDate classDate,
        String timeSlot,
        String bowType,
        String bowCategory,
        String status
) {
}
