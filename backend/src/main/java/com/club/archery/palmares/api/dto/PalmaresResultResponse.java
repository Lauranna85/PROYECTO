package com.club.archery.palmares.api.dto;

public record PalmaresResultResponse(
        Long resultId,
        Long championshipId,
        String championshipName,
        Long memberId,
        String memberFullName,
        Integer rankingPosition,
        Integer score,
        boolean wonChampionship,
        String notes
) {
}
