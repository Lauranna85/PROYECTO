package com.club.archery.classschedule.api.dto;

import com.club.archery.classschedule.domain.TimeSlot;
import com.club.archery.member.domain.BowCategory;
import com.club.archery.member.domain.BowType;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CreateClassSessionRequest(
        @NotNull(message = "La fecha de la clase es obligatoria.")
        @FutureOrPresent(message = "La fecha de la clase debe ser hoy o posterior.")
        LocalDate classDate,
        @NotNull(message = "El turno es obligatorio.")
        TimeSlot timeSlot,
        @NotNull(message = "El tipo de arco es obligatorio.")
        BowType bowType,
        @NotNull(message = "La categoria del arco es obligatoria.")
        BowCategory bowCategory,
        @Size(max = 1000, message = "Las notas deben tener como maximo 1000 caracteres.")
        String notes
) {
}
