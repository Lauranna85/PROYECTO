package com.club.archery.reservation.api.dto;

import com.club.archery.classschedule.domain.TimeSlot;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record CreateReservationRequest(
        @NotNull(message = "La fecha de la reserva es obligatoria.")
        @FutureOrPresent(message = "La fecha de la reserva debe ser hoy o posterior.")
        LocalDate reservationDate,
        @NotNull(message = "El turno es obligatorio.") TimeSlot timeSlot,
        String notes
) {
}
