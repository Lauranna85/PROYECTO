package com.club.archery.member.api.dto;

public record AdminMemberDirectorySummaryResponse(
        long totalMembers,
        long activeMembers,
        long disabledMembers
) {
}
