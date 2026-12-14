package com.club.archery.member.application;

public class MemberNotFoundException extends RuntimeException {

    public MemberNotFoundException(Long memberId) {
        super("No se encontró el miembro con identificador '" + memberId + "'.");
    }
}
