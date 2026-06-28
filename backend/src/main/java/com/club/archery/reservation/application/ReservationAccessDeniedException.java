package com.club.archery.reservation.application;

public class ReservationAccessDeniedException extends RuntimeException {

    public ReservationAccessDeniedException() {
        super("No tiene permiso para realizar esta accion sobre reservas.");
    }
}
