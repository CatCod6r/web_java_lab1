package com.example.lab1.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("NoAuthSecurityConfig Unit Tests")
class NoAuthProfileTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    SecurityAutoConfiguration.class,
                    ServletWebSecurityAutoConfiguration.class))
            .withUserConfiguration(NoAuthSecurityConfig.class);

    @Test
    @DisplayName("Refuses to start when no-auth is combined with prod profile")
    void refusesToStartWithProductionProfile() {
        contextRunner
                .withPropertyValues("spring.profiles.active=no-auth,prod")
                .run(context -> assertThat(context)
                        .hasFailed()
                        .getFailure()
                        .rootCause()
                        .isInstanceOf(IllegalStateException.class)
                        .hasMessageContaining("must not be combined with production profiles"));
    }

    @Test
    @DisplayName("Starts cleanly when only no-auth profile is active")
    void startsWithNoAuthProfileOnly() {
        contextRunner
                .withPropertyValues("spring.profiles.active=no-auth")
                .run(context -> assertThat(context).hasNotFailed());
    }
}
