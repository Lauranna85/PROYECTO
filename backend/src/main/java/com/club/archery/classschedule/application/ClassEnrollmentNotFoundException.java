package com.club.archery.classschedule.application;

public class ClassEnrollmentNotFoundException extends RuntimeException {

    public ClassEnrollmentNotFoundException(Long enrollmentId, Long classSessionId) {
        super("No se encontro la inscripcion " + enrollmentId + " para la clase " + classSessionId + ".");
    }
}
