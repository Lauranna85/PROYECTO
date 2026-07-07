package com.club.archery.fata.api.dto;

import java.util.List;

public record FataRankingGroupResponse(
        String category,
        String bowType,
        String competitionCategory,
        List<FataRankingEntryResponse> entries
) {
}
