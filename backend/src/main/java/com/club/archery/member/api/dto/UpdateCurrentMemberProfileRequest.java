package com.club.archery.member.api.dto;

import com.club.archery.member.domain.BowCategory;
import com.club.archery.member.domain.BowType;
import com.club.archery.member.domain.CompetitionCategory;
import jakarta.validation.constraints.NotBlank;

public record UpdateCurrentMemberProfileRequest(
        @NotBlank(message = "El nombre es obligatorio.") String firstName,
        @NotBlank(message = "El apellido es obligatorio.") String lastName,
        @NotBlank(message = "El telefono es obligatorio.") String phone,
        BowType bowType,
        BowCategory bowCategory,
        CompetitionCategory competitionCategory
) {
}
