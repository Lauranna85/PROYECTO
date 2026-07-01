package com.club.archery.member.api.dto;

public record AdminMemberActionResponse(
        Long memberId,
        String accountStatus,
        String message
) {
}
