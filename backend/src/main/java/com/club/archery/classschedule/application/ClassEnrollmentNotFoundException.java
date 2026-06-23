package com.club.archery.classschedule.application;

public class ClassEnrollmentNotFoundException extends RuntimeException {

    public ClassEnrollmentNotFoundException(Long enrollmentId, Long classSessionId) {
        super("Enrollment " + enrollmentId + " was not found for class session " + classSessionId + ".");
    }
}
