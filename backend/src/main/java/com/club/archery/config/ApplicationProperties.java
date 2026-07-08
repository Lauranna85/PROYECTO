package com.club.archery.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.Valid;
import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app")
public class ApplicationProperties {

    @Valid
    private final Security security = new Security();

    @Valid
    private final Fata fata = new Fata();

    @Getter
    @Setter
    public static class Security {

        @Valid
        private final Jwt jwt = new Jwt();
    }

    @Getter
    @Setter
    public static class Jwt {

        private static final String EXAMPLE_SECRET = "replace-with-a-strong-local-secret";
        private static final String LEGACY_FALLBACK_SECRET = "change-me-for-local-dev";

        @NotBlank
        private String secret;

        private long accessTokenMinutes = 15;

        private long refreshTokenDays = 30;

        @AssertTrue(message = "Debe configurarse app.security.jwt.secret con un valor secreto real")
        public boolean isSecretConfigured() {
            return secret != null
                    && !secret.isBlank()
                    && !secret.contains("${")
                    && !EXAMPLE_SECRET.equals(secret)
                    && !LEGACY_FALLBACK_SECRET.equals(secret);
        }
    }

    @Getter
    @Setter
    public static class Fata {

        @Valid
        private final AutoSync autoSync = new AutoSync();
    }

    @Getter
    @Setter
    public static class AutoSync {

        private boolean enabled = true;

        private Duration fixedDelay = Duration.ofHours(48);

        private Duration initialDelay = Duration.ofMinutes(10);
    }
}
