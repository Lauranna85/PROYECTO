package com.club.archery.championship.api.dto;

public record ChampionshipResultResponse(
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
