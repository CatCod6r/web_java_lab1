package com.example.lab1.security.apikey;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * Verifies presented API keys against configured SHA-256 digests using constant-time comparison.
 */
@Slf4j
public class ApiKeyAuthenticationProvider implements AuthenticationProvider {

    private static final int MAX_API_KEY_LENGTH = 256;

    private final List<RegisteredClient> clients = new ArrayList<>();

    public ApiKeyAuthenticationProvider(ApiKeyProperties properties) {
        properties.apiKeys().forEach((clientName, client) -> {
            if (client.keySha256().isEmpty()) {
                log.info("API key client '{}' has no key configured and cannot log in", clientName);
                return;
            }
            List<GrantedAuthority> authorities = client.roles().stream()
                    .sorted()
                    .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();
            clients.add(new RegisteredClient(clientName, HexFormat.of().parseHex(client.keySha256()), authorities));
        });
    }

    @Override
    public Authentication authenticate(Authentication authentication) {
        String apiKey = (String) authentication.getCredentials();
        if (apiKey == null || apiKey.isBlank() || apiKey.length() > MAX_API_KEY_LENGTH) {
            throw new BadCredentialsException("Invalid API key");
        }
        byte[] presentedHash = sha256(apiKey);
        return clients.stream()
                .filter(client -> MessageDigest.isEqual(client.keyHash(), presentedHash))
                .findFirst()
                .map(client -> ApiKeyAuthenticationToken.authenticated(client.name(), client.authorities()))
                .orElseThrow(() -> new BadCredentialsException("Invalid API key"));
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return ApiKeyAuthenticationToken.class.isAssignableFrom(authentication);
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private record RegisteredClient(String name, byte[] keyHash, List<GrantedAuthority> authorities) {
    }
}
