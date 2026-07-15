package com.club.archery.security;

import com.club.archery.reservation.api.ReservationAuthorizationService;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            RestAuthenticationEntryPoint authenticationEntryPoint,
            JwtAuthenticationFilter jwtAuthenticationFilter,
            ReservationAuthorizationService reservationAuthorizationService
    ) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exception -> exception.authenticationEntryPoint(authenticationEntryPoint))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/api/v1/auth/register", "/api/v1/auth/login", "/api/v1/auth/refresh", "/api/v1/auth/logout").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/fata/**").permitAll()
                        .requestMatchers("/api/v1/admin/fata/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/admin/palmares/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/admin/members/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/admin/member-requests/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/admin/profile/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/admin/reservations/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/admin/classes/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/classes/pending-enrollments").hasAnyRole("MONITOR", "ADMIN")
                        .requestMatchers("/api/v1/classes/*/enrollments/*/confirm", "/api/v1/classes/*/enrollments/*/reject")
                        .hasAnyRole("MONITOR", "ADMIN")
                        .requestMatchers("/api/v1/classes/*/cancel").hasAnyRole("MONITOR", "ADMIN")
                        .requestMatchers("/api/v1/classes/*/enrollments").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/classes").hasAnyRole("MONITOR", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/classes").authenticated()
                        .requestMatchers("/api/v1/reservations/pending").hasAnyRole("MONITOR", "ADMIN")
                        .requestMatchers("/api/v1/reservations/*/approve", "/api/v1/reservations/*/reject")
                        .hasAnyRole("MONITOR", "ADMIN")
                        .requestMatchers("/api/v1/reservations/*/cancel").access(reservationAuthorizationService)
                        .requestMatchers("/api/v1/reservations/availability", "/api/v1/reservations")
                        .authenticated()
                        .requestMatchers("/api/v1/palmares/**").authenticated()
                        .requestMatchers("/api/v1/members/me").authenticated()
                        .requestMatchers("/api/v1/members/**").hasRole("ADMIN")
                        .anyRequest().denyAll())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.security.cors.allowed-origins:http://localhost:4200}") List<String> allowedOrigins
    ) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(allowedOrigins);
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "Origin", "X-Requested-With"));
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
