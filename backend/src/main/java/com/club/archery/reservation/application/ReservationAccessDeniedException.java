package com.club.archery.reservation.application;

public class ReservationAccessDeniedException extends RuntimeException {

    public ReservationAccessDeniedException() {
        super("No tienes permiso para realizar esta acción sobre reservas.");
    }
}
