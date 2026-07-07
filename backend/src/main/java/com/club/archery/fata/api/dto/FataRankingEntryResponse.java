package com.club.archery.fata.api.dto;

import java.math.BigDecimal;

public record FataRankingEntryResponse(
        Integer rankingPosition,
        String athleteName,
        String clubName,
        BigDecimal points
) {
}
