package com.club.archery.reservation.api.dto;

import com.club.archery.classschedule.domain.TimeSlot;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record CreateReservationRequest(
        @NotNull(message = "targetId is required.") Long targetId,
        @NotNull(message = "reservationDate is required.") @FutureOrPresent(message = "reservationDate must be today or later.") LocalDate reservationDate,
        @NotNull(message = "timeSlot is required.") TimeSlot timeSlot,
        String notes
) {
}
