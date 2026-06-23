package com.club.archery.member.application;

public class DuplicateMemberRegistrationException extends RuntimeException {

    public DuplicateMemberRegistrationException() {
        super("A member with the provided registration data already exists.");
    }
}
