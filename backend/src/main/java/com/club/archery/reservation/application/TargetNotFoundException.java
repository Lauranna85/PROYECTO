package com.club.archery.reservation.application;

public class TargetNotFoundException extends RuntimeException {

    public TargetNotFoundException(Long targetId) {
        super("No se encontro el blanco %d o esta inactivo.".formatted(targetId));
    }
}
