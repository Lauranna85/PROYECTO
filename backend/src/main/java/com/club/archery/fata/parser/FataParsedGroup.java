package com.club.archery.fata.parser;

import java.util.List;

public record FataParsedGroup(
        String category,
        String bowType,
        String competitionCategory,
        String rankingUrl,
        List<FataParsedEntry> entries
) {
}
