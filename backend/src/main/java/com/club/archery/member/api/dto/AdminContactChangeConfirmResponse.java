package com.club.archery.member.api.dto;

public record AdminContactChangeConfirmResponse(
        MemberProfileResponse member,
        String message
) {
}
