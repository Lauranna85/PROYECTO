package com.club.archery.common.application;

import com.club.archery.classschedule.domain.TimeSlot;
import com.club.archery.member.domain.AccountStatus;

public final class UserVisibleEnumFormatter {

    private UserVisibleEnumFormatter() {
    }

    public static String formatTimeSlot(TimeSlot timeSlot) {
        return switch (timeSlot) {
            case MORNING -> "mañana";
            case AFTERNOON -> "tarde";
        };
    }

    public static String formatAccountStatus(AccountStatus accountStatus) {
        return switch (accountStatus) {
            case PENDING_APPROVAL -> "pendiente de aprobación";
            case ACTIVE -> "activo";
            case REJECTED -> "rechazado";
            case DISABLED -> "deshabilitado";
        };
    }
}
