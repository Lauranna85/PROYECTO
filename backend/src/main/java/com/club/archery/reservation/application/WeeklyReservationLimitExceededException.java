package com.club.archery.reservation.application;

import java.time.LocalDate;

public class WeeklyReservationLimitExceededException extends RuntimeException {

    public WeeklyReservationLimitExceededException(LocalDate reservationDate) {
        super("Students can only keep one active reservation request per ISO week (Monday-Sunday). Limit hit for week containing %s."
                .formatted(reservationDate));
    }
}
