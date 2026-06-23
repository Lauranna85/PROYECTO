package com.club.archery.member.application;

public class DuplicateMemberEmailException extends RuntimeException {

    public DuplicateMemberEmailException(String email) {
        super("A member with email '" + email + "' already exists.");
    }
}
