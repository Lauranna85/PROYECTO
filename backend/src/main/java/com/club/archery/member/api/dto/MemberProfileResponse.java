package com.club.archery.member.api.dto;

import java.time.LocalDate;
import java.util.Set;

public record MemberProfileResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String phone,
        LocalDate birthDate,
        String dni,
        String licenseNumber,
        LocalDate licenseExpiryDate,
        String accountStatus,
        String memberType,
        String bowType,
        String bowCategory,
        String competitionCategory,
        Set<String> roles
) {
}
