package com.club.archery.member.application;

public class DuplicateMemberDniException extends RuntimeException {

    public DuplicateMemberDniException(String dni) {
        super("Ya existe un miembro con el DNI '" + dni + "'.");
    }
}
