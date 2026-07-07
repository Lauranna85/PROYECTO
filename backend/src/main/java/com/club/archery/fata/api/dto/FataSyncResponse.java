package com.club.archery.fata.api.dto;

import java.time.LocalDateTime;

public record FataSyncResponse(
        Long syncRunId,
        Long snapshotId,
        String sourceCode,
        String status,
        LocalDateTime startedAt,
        LocalDateTime finishedAt,
        int entriesImported
) {
}
