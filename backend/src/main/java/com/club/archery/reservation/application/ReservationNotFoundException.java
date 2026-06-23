package com.club.archery.reservation.application;

public class ReservationNotFoundException extends RuntimeException {

    public ReservationNotFoundException(Long reservationId) {
        super("Reservation %d was not found.".formatted(reservationId));
    }
}
