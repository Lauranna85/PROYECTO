package com.club.archery.reservation.application;

public class ReservationAccessDeniedException extends RuntimeException {

    public ReservationAccessDeniedException() {
        super("You are not allowed to perform this reservation action.");
    }
}
