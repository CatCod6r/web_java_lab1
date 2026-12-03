package com.example.lab1.security.apikey;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.Map;
import java.util.Set;

/**
 * Configuration properties for machine clients authenticating with an API key
 * under {@code application.security.api-keys.<client>}.
 */
@Validated
@ConfigurationProperties("application.security")
public record ApiKeyProperties(@Valid Map<String, Client> apiKeys) {

    public ApiKeyProperties {
        apiKeys = apiKeys == null ? Map.of() : Map.copyOf(apiKeys);
    }

    /**
     * @param keySha256 SHA-256 hex digest of the API key; empty disables login for this client
     * @param roles     roles granted to the client without the {@code ROLE_} prefix
     */
    public record Client(
            @Pattern(regexp = "|[0-9a-fA-F]{64}", message = "must be empty or a SHA-256 hash in hex (64 characters)")
            String keySha256,
            Set<String> roles
    ) {

        public Client {
            keySha256 = keySha256 == null ? "" : keySha256;
            roles = roles == null ? Set.of() : Set.copyOf(roles);
        }
    }
}
