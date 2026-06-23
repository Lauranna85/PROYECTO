package com.club.archery.reservation.application;

import java.time.LocalDate;

public class TargetReservationConflictException extends RuntimeException {

    public TargetReservationConflictException(Long targetId, LocalDate reservationDate, String timeSlot) {
        super("Target %d is already reserved for %s %s.".formatted(targetId, reservationDate, timeSlot));
    }
}
