package com.club.archery.championship.api.dto;

import java.time.LocalDateTime;

public record ChampionshipParticipationNoticeResponse(
        Long noticeId,
        Long championshipId,
        Long memberId,
        String notes,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
