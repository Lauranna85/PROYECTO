package com.club.archery.auth.api.dto;

import com.club.archery.member.domain.BowCategory;
import com.club.archery.member.domain.BowType;
import com.club.archery.member.domain.CompetitionCategory;
import com.club.archery.member.domain.MemberType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import java.time.LocalDate;

public record RegisterRequest(
        @NotBlank String firstName,
        @NotBlank String lastName,
        @Email @NotBlank String email,
        @NotBlank String password,
        @NotBlank String phone,
        @NotNull @Past LocalDate birthDate,
        @NotBlank String dni,
        @NotBlank String licenseNumber,
        @NotNull LocalDate licenseExpiryDate,
        @NotNull MemberType memberType,
        BowType bowType,
        BowCategory bowCategory,
        CompetitionCategory competitionCategory
) {
}
