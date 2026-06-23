package com.club.archery.member.api.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

public record PendingMemberRequestResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String phone,
        String dni,
        LocalDate birthDate,
        String licenseNumber,
        LocalDate licenseExpiryDate,
        String memberType,
        String accountStatus,
        Set<String> roles,
        LocalDateTime createdAt
) {
}
