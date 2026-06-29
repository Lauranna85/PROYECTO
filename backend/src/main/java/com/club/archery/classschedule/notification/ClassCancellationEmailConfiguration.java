package com.club.archery.classschedule.notification;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClassCancellationEmailConfiguration {

    @Bean
    @ConditionalOnProperty(
            prefix = "app.notifications.class-cancellation",
            name = "email-provider",
            havingValue = "log",
            matchIfMissing = true
    )
    ClassCancellationEmailSender loggingClassCancellationEmailSender() {
        return new LoggingClassCancellationEmailSender();
    }

    @Bean
    @ConditionalOnProperty(
            prefix = "app.notifications.class-cancellation",
            name = "email-provider",
            havingValue = "brevo"
    )
    ClassCancellationEmailSender unsupportedBrevoClassCancellationEmailSender() {
        throw new IllegalStateException(
                "app.notifications.class-cancellation.email-provider=brevo is reserved for the future Brevo integration and is not implemented yet. Keep it set to 'log' for now."
        );
    }
}
