package com.club.archery.classschedule.notification;

import com.club.archery.classschedule.domain.TimeSlot;
import java.time.LocalDate;

public record ClassCancellationEmailCommand(
        String recipientEmail,
        String recipientName,
        String cancelledByName,
        LocalDate classDate,
        TimeSlot timeSlot,
        String bowType,
        String bowCategory,
        String cancellationReason,
        String notes
) {
}
