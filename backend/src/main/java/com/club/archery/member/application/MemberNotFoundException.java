package com.club.archery.member.application;

public class MemberNotFoundException extends RuntimeException {

    public MemberNotFoundException(Long memberId) {
        super("Member with id '" + memberId + "' was not found.");
    }
}
