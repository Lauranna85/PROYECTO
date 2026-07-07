package com.club.archery.fata.api.dto;

import java.time.LocalDateTime;

public record FataSourceSummaryResponse(
        String sourceCode,
        String sourceUrl,
        boolean active,
        boolean syncSupported,
        String latestSyncStatus,
        LocalDateTime latestSyncStartedAt,
        LocalDateTime latestSyncFinishedAt,
        Long latestEntryCount
) {
}
