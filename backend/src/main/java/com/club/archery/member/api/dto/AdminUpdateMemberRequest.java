package com.club.archery.member.api.dto;

import com.club.archery.member.domain.BowCategory;
import com.club.archery.member.domain.BowType;
import com.club.archery.member.domain.CompetitionCategory;
import com.club.archery.member.domain.MemberType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record AdminUpdateMemberRequest(
        @NotBlank(message = "El nombre es obligatorio.") String firstName,
        @NotBlank(message = "El apellido es obligatorio.") String lastName,
        @NotBlank(message = "El correo electrónico es obligatorio.")
        @Email(message = "El correo electrónico no es válido.")
        String email,
        @NotBlank(message = "El teléfono es obligatorio.") String phone,
        @NotBlank(message = "El DNI es obligatorio.") String dni,
        @NotNull(message = "La fecha de nacimiento es obligatoria.") LocalDate birthDate,
        @NotBlank(message = "El número de licencia es obligatorio.") String licenseNumber,
        @NotNull(message = "La fecha de vencimiento de la licencia es obligatoria.") LocalDate licenseExpiryDate,
        @NotNull(message = "El tipo de miembro es obligatorio.") MemberType memberType,
        @NotNull(message = "El estado de la cuenta es obligatorio.") AdminEditableAccountStatus accountStatus,
        BowType bowType,
        BowCategory bowCategory,
        CompetitionCategory competitionCategory
) {
}
