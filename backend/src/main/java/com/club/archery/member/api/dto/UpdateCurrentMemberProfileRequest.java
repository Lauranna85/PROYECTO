package com.club.archery.member.api.dto;

import com.club.archery.member.domain.BowCategory;
import com.club.archery.member.domain.BowType;
import com.club.archery.member.domain.CompetitionCategory;
import jakarta.validation.constraints.NotBlank;

public record UpdateCurrentMemberProfileRequest(
        @NotBlank String firstName,
        @NotBlank String lastName,
        @NotBlank String phone,
        BowType bowType,
        BowCategory bowCategory,
        CompetitionCategory competitionCategory
) {
}
