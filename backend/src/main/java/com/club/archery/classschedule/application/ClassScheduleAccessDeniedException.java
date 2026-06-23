package com.club.archery.classschedule.application;

public class ClassScheduleAccessDeniedException extends RuntimeException {

    public ClassScheduleAccessDeniedException() {
        super("You are not allowed to perform this class operation.");
    }
}
