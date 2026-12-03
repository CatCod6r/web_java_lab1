package com.example.lab1.security;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

/**
 * Enables {@code @PreAuthorize} and {@code @PostAuthorize} checks on services
 * when authentication is active (disabled under {@code no-auth}).
 */
@Configuration
@EnableMethodSecurity
@Profile("!no-auth")
public class MethodSecurityConfig {
}
