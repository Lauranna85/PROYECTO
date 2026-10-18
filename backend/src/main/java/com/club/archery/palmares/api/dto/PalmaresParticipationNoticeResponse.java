package com.club.archery.palmares.api.dto;

import java.time.LocalDateTime;

public record PalmaresParticipationNoticeResponse(
        Long noticeId,
        Long championshipId,
        Long memberId,
        String notes,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
