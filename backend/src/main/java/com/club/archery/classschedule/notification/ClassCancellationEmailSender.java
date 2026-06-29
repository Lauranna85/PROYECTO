package com.club.archery.classschedule.notification;

public interface ClassCancellationEmailSender {

    void sendCancellationNotice(ClassCancellationEmailCommand command);
}
