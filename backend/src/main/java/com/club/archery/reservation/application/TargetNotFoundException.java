package com.club.archery.reservation.application;

public class TargetNotFoundException extends RuntimeException {

    public TargetNotFoundException(Long targetId) {
        super("No se encontró la diana %d o está inactiva.".formatted(targetId));
    }
}
