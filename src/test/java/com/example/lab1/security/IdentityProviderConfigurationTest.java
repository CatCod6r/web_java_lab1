package com.example.lab1.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.OAuth2ResourceServerAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Identity Provider Configuration Tests")
class IdentityProviderConfigurationTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(OAuth2ResourceServerAutoConfiguration.class))
            .withBean(JsonMapper.class, () -> JsonMapper.builder().build())
            .withUserConfiguration(SecurityConfig.class);

    @Test
    @DisplayName("Application fails to start without jwk-set-uri or issuer-uri configured")
    void failsToStartWithoutJwtDecoderConfiguration() {
        contextRunner.run(context -> assertThat(context)
                .hasFailed()
                .getFailure()
                .hasMessageContaining("JwtDecoder"));
    }
}
