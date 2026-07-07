package com.club.archery.fata.parser;

import java.math.BigDecimal;

public record FataParsedEntry(
        Integer rankingPosition,
        String athleteName,
        String clubName,
        BigDecimal points,
        String detailUrl
) {
}
