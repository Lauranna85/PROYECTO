package com.club.archery.classschedule.api.dto;

import com.club.archery.classschedule.domain.TimeSlot;
import com.club.archery.member.domain.BowCategory;
import com.club.archery.member.domain.BowType;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CreateClassSessionRequest(
        @NotNull(message = "Class date is required.")
        @FutureOrPresent(message = "Class date must be today or later.")
        LocalDate classDate,
        @NotNull(message = "Time slot is required.")
        TimeSlot timeSlot,
        @NotNull(message = "Bow type is required.")
        BowType bowType,
        @NotNull(message = "Bow category is required.")
        BowCategory bowCategory,
        @Size(max = 1000, message = "Notes must be at most 1000 characters.")
        String notes
) {
}
