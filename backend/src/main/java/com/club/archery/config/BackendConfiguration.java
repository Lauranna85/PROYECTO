package com.club.archery.config;

import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ApplicationProperties.class)
public class BackendConfiguration {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
