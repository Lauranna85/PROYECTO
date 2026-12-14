package com.club.archery.reservation.application;

import java.time.LocalDate;

public class TargetReservationConflictException extends RuntimeException {

    public TargetReservationConflictException(Long targetId, LocalDate reservationDate, String timeSlot) {
        super("La diana %d ya está reservada para %s en el turno %s.".formatted(targetId, reservationDate, timeSlot));
    }

    public TargetReservationConflictException(LocalDate reservationDate, String timeSlot) {
        super("No hay plazas disponibles para %s en el turno %s.".formatted(reservationDate, timeSlot));
    }
}
