package com.club.archery.fata.api.dto;

import java.time.LocalDateTime;
import java.util.List;

public record AdminFataSourceResponse(
        String sourceCode,
        String sourceName,
        String seasonLabel,
        String competitionType,
        String sourceUrl,
        boolean active,
        boolean syncSupported,
        Long latestSyncRunId,
        String latestSyncStatus,
        LocalDateTime latestSyncStartedAt,
        LocalDateTime latestSyncFinishedAt,
        LocalDateTime latestSuccessfulSyncFinishedAt,
        LocalDateTime latestSnapshotFetchedAt,
        Long latestEntryCount,
        String latestSyncErrorMessage,
        List<FataSyncRunSummaryResponse> recentRuns
) {
}
