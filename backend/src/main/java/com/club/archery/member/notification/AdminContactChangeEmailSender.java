package com.club.archery.member.notification;

public interface AdminContactChangeEmailSender {

    void sendVerificationCode(AdminContactChangeEmailCommand command);

    AdminContactChangeEmailDeliveryMode deliveryMode();
}
