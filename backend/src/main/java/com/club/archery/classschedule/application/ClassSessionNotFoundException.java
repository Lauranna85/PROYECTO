package com.club.archery.classschedule.application;

public class ClassSessionNotFoundException extends RuntimeException {

    public ClassSessionNotFoundException(Long sessionId) {
        super("Class session " + sessionId + " was not found.");
    }
}
