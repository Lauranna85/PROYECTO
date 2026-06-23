package com.club.archery.championship.api.dto;

import java.time.LocalDate;

public record ChampionshipDetailResponse(
        Long id,
        String name,
        String modality,
        String environmentType,
        String location,
        LocalDate startDate,
        LocalDate endDate,
        String sourceType,
        String externalUrl,
        boolean active,
        long participationNoticeCount,
        boolean currentMemberHasParticipationNotice,
        Long currentMemberParticipationNoticeId
) {
}
