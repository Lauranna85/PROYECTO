package com.club.archery.classschedule.application;

public class ClassScheduleAccessDeniedException extends RuntimeException {

    public ClassScheduleAccessDeniedException() {
        super("No tienes permiso para realizar esta acción sobre clases.");
    }

    public ClassScheduleAccessDeniedException(String message) {
        super(message);
    }
}
