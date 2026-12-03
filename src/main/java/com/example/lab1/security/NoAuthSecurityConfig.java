package com.example.lab1.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Development-only configuration allowing unauthenticated access to all endpoints
 * when the {@code no-auth} profile is enabled. Refuses to start with {@code prod}/{@code production}.
 */
@Slf4j
@Configuration
@EnableWebSecurity
@Profile("no-auth")
public class NoAuthSecurityConfig {

    private static final Profiles PRODUCTION = Profiles.of("prod", "production");

    @Bean
    SecurityFilterChain noAuthFilterChain(HttpSecurity http, Environment environment) {
        if (environment.acceptsProfiles(PRODUCTION)) {
            throw new IllegalStateException(
                    "Profile 'no-auth' disables authentication and must not be combined with production profiles");
        }
        log.warn("Profile 'no-auth' is active: all endpoints are accessible without authentication. Local use only.");
        return http
                .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
                .csrf(AbstractHttpConfigurer::disable)
                .build();
    }
}
