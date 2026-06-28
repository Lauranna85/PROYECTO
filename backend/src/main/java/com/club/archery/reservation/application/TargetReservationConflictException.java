package com.club.archery.reservation.application;

import java.time.LocalDate;

public class TargetReservationConflictException extends RuntimeException {

    public TargetReservationConflictException(Long targetId, LocalDate reservationDate, String timeSlot) {
        super("El blanco %d ya esta reservado para %s en el turno %s.".formatted(targetId, reservationDate, timeSlot));
    }

    public TargetReservationConflictException(LocalDate reservationDate, String timeSlot) {
        super("No hay cupo disponible para %s en el turno %s.".formatted(reservationDate, timeSlot));
    }
}
