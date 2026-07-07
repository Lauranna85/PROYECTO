package com.club.archery.member.notification;

import java.time.LocalDateTime;

public record AdminContactChangeEmailCommand(
        String recipientEmail,
        String recipientName,
        String verificationCode,
        String pendingEmail,
        String pendingPhone,
        LocalDateTime expiresAt
) {
}
