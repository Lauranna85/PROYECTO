package com.club.archery.member.application;

public class DuplicateMemberDniException extends RuntimeException {

    public DuplicateMemberDniException(String dni) {
        super("A member with DNI '" + dni + "' already exists.");
    }
}
