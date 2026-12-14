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
        @NotBlank(message = "El nombre es obligatorio.") String firstName,
        @NotBlank(message = "El apellido es obligatorio.") String lastName,
        @Email(message = "El correo electrónico debe tener un formato válido.") @NotBlank(message = "El correo electrónico es obligatorio.") String email,
        @NotBlank(message = "La contraseña es obligatoria.") String password,
        @NotBlank(message = "El teléfono es obligatorio.") String phone,
        @NotNull(message = "La fecha de nacimiento es obligatoria.") @Past(message = "La fecha de nacimiento debe ser anterior a hoy.") LocalDate birthDate,
        @NotBlank(message = "El DNI es obligatorio.") String dni,
        @NotBlank(message = "El número de licencia es obligatorio.") String licenseNumber,
        @NotNull(message = "La fecha de vencimiento de la licencia es obligatoria.") LocalDate licenseExpiryDate,
        @NotNull(message = "El tipo de miembro es obligatorio.") MemberType memberType,
        BowType bowType,
        BowCategory bowCategory,
        CompetitionCategory competitionCategory
) {
}
