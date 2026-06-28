package com.club.archery.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class ApplicationPropertiesValidationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class))
            .withUserConfiguration(BackendConfiguration.class);

    @Test
    void shouldFailWhenJwtSecretUsesPlaceholderValue() {
        contextRunner
                .withPropertyValues("app.security.jwt.secret=replace-with-a-strong-local-secret")
                .run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure())
                    .hasStackTraceContaining("Debe configurarse app.security.jwt.secret con un valor secreto real");
                 });
    }

    @Test
    void shouldFailWhenJwtSecretUsesLegacyComposeFallbackValue() {
        contextRunner
                .withPropertyValues("app.security.jwt.secret=change-me-for-local-dev")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasStackTraceContaining("Debe configurarse app.security.jwt.secret con un valor secreto real");
                });
    }

    @Test
    void shouldBindWhenJwtSecretIsConfigured() {
        contextRunner
                .withPropertyValues("app.security.jwt.secret=replace-with-a-real-secret")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBean(ApplicationProperties.class).getSecurity().getJwt().getSecret())
                            .isEqualTo("replace-with-a-real-secret");
                });
    }
}
