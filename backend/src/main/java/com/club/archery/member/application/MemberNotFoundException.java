package com.club.archery.member.application;

public class MemberNotFoundException extends RuntimeException {

    public MemberNotFoundException(Long memberId) {
        super("No se encontro el miembro con id '" + memberId + "'.");
    }
}
