package com.club.archery.member.api.dto;

import java.time.LocalDateTime;
import java.util.Set;

public record MemberRequestDecisionResponse(
        Long memberId,
        String firstName,
        String lastName,
        String accountStatus,
        String memberType,
        Set<String> roles,
        LocalDateTime approvedAt,
        String message
) {
}
