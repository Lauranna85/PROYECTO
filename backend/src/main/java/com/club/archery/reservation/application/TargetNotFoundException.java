package com.club.archery.reservation.application;

public class TargetNotFoundException extends RuntimeException {

    public TargetNotFoundException(Long targetId) {
        super("Target %d was not found or is inactive.".formatted(targetId));
    }
}
