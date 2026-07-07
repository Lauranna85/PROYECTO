package com.club.archery.member.notification;

import java.time.format.DateTimeFormatter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LoggingAdminContactChangeEmailSender implements AdminContactChangeEmailSender {

    private static final Logger LOGGER = LoggerFactory.getLogger(LoggingAdminContactChangeEmailSender.class);
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Override
    public void sendVerificationCode(AdminContactChangeEmailCommand command) {
        LOGGER.info(
                "Admin contact-change verification recorded in logs only; real email delivery is not configured yet. to={} code={} pendingEmail={} pendingPhone={} expiresAt={}",
                command.recipientEmail(),
                command.verificationCode(),
                command.pendingEmail(),
                command.pendingPhone(),
                command.expiresAt().format(DATE_TIME_FORMATTER)
        );
    }

    @Override
    public AdminContactChangeEmailDeliveryMode deliveryMode() {
        return AdminContactChangeEmailDeliveryMode.LOG_ONLY;
    }
}
