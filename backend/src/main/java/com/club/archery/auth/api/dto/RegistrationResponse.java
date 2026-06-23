package com.club.archery.auth.api.dto;

import java.util.Set;

public record RegistrationResponse(
        Long memberId,
        String email,
        String accountStatus,
        String memberType,
        Set<String> roles,
        String message
) {
}
