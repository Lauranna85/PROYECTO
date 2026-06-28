package com.club.archery.member.application;

public class DuplicateMemberEmailException extends RuntimeException {

    public DuplicateMemberEmailException(String email) {
        super("Ya existe un miembro con el correo electronico '" + email + "'.");
    }
}
