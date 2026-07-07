package com.club.archery.fata.api.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record FataLatestRankingResponse(
        String sourceCode,
        String sourceUrl,
        LocalDate rankingDate,
        LocalDateTime fetchedAt,
        int totalEntries,
        List<FataRankingGroupResponse> groups
) {
}
