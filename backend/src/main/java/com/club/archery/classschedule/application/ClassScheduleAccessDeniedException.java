package com.club.archery.classschedule.application;

public class ClassScheduleAccessDeniedException extends RuntimeException {

    public ClassScheduleAccessDeniedException() {
        super("No tiene permiso para realizar esta accion sobre clases.");
    }

    public ClassScheduleAccessDeniedException(String message) {
        super(message);
    }
}
