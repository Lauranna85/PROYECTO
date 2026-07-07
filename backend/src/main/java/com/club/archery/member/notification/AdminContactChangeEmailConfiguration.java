package com.club.archery.member.notification;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AdminContactChangeEmailConfiguration {

    @Bean
    @ConditionalOnProperty(
            prefix = "app.notifications.admin-contact-change",
            name = "email-provider",
            havingValue = "log",
            matchIfMissing = true
    )
    AdminContactChangeEmailSender loggingAdminContactChangeEmailSender() {
        return new LoggingAdminContactChangeEmailSender();
    }

    @Bean
    @ConditionalOnProperty(
            prefix = "app.notifications.admin-contact-change",
            name = "email-provider",
            havingValue = "brevo"
    )
    AdminContactChangeEmailSender unsupportedBrevoAdminContactChangeEmailSender() {
        throw new IllegalStateException(
                "app.notifications.admin-contact-change.email-provider=brevo is reserved for the future Brevo integration and is not implemented yet. Keep it set to 'log' for now."
        );
    }
}
