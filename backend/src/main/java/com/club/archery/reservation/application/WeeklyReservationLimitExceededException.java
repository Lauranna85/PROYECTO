package com.club.archery.reservation.application;

import java.time.LocalDate;

public class WeeklyReservationLimitExceededException extends RuntimeException {

    public WeeklyReservationLimitExceededException(LocalDate reservationDate) {
        super("Los alumnos solo pueden mantener una reserva activa por semana ISO (de lunes a domingo). Se alcanzó el límite para la semana que contiene %s."
                .formatted(reservationDate));
    }
}
