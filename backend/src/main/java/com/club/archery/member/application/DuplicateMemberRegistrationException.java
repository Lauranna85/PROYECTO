package com.club.archery.member.application;

public class DuplicateMemberRegistrationException extends RuntimeException {

    public DuplicateMemberRegistrationException() {
        super("Ya existe un miembro con los datos de registro proporcionados.");
    }
}
