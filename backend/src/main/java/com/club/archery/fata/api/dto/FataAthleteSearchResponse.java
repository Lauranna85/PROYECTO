package com.club.archery.fata.api.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record FataAthleteSearchResponse(
        String sourceCode,
        String sourceUrl,
        LocalDate rankingDate,
        LocalDateTime fetchedAt,
        int totalPublishedEntries,
        int totalMatchingEntries,
        List<FataRankingGroupResponse> groups
) {
}
