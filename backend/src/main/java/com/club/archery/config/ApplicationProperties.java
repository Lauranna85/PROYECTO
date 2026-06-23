package com.club.archery.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.Valid;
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

        @AssertTrue(message = "app.security.jwt.secret must be configured with a real secret value")
        public boolean isSecretConfigured() {
            return secret != null
                    && !secret.isBlank()
                    && !secret.contains("${")
                    && !EXAMPLE_SECRET.equals(secret)
                    && !LEGACY_FALLBACK_SECRET.equals(secret);
        }
    }
}
