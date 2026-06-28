package com.club.archery.reservation.application;

public class ReservationNotFoundException extends RuntimeException {

    public ReservationNotFoundException(Long reservationId) {
        super("No se encontro la reserva %d.".formatted(reservationId));
    }
}
