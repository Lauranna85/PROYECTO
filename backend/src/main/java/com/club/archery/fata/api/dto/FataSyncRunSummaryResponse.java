package com.club.archery.fata.api.dto;

import java.time.LocalDateTime;

public record FataSyncRunSummaryResponse(
        Long syncRunId,
        String status,
        LocalDateTime startedAt,
        LocalDateTime finishedAt,
        Long entriesImported,
        String errorMessage
) {
}
