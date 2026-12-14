package com.club.archery.classschedule.application;

public class ClassSessionNotFoundException extends RuntimeException {

    public ClassSessionNotFoundException(Long sessionId) {
        super("No se encontró la clase " + sessionId + ".");
    }
}
