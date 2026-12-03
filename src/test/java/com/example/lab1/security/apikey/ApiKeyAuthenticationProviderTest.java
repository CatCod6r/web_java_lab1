package com.example.lab1.security.apikey;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ApiKeyAuthenticationProvider Unit Tests")
class ApiKeyAuthenticationProviderTest {

    // SHA-256 of "committee-local-key"
    private static final String COMMITTEE_SHA256 = "91c582005df797145d5bcfe9bafd905d1bd733d9c4317fd6c6bcfbab9102c196";
    // SHA-256 of "auditor-key"
    private static final String AUDITOR_SHA256 = "06b3ec2642573fb917162a7cf312f38922f68dd64a49027ff2d602921e1791fb";

    private final ApiKeyAuthenticationProvider provider = new ApiKeyAuthenticationProvider(new ApiKeyProperties(clients()));

    @Test
    @DisplayName("Authenticates valid API key and assigns ROLE_ prefixed authorities")
    void authenticatesValidKey() {
        Authentication result = provider.authenticate(ApiKeyAuthenticationToken.unauthenticated("committee-local-key"));

        assertThat(result.isAuthenticated()).isTrue();
        assertThat(result.getPrincipal()).isEqualTo("intergalactic-committee");
        assertThat(result.getCredentials()).isNull();
        assertThat(result.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_AUDITOR", "ROLE_COMMITTEE");
    }

    @Test
    @DisplayName("Rejects unknown, null, blank, or oversized API keys")
    void rejectsInvalidKeys() {
        assertThatThrownBy(() -> provider.authenticate(ApiKeyAuthenticationToken.unauthenticated("wrong-key")))
                .isInstanceOf(BadCredentialsException.class);
        assertThatThrownBy(() -> provider.authenticate(ApiKeyAuthenticationToken.unauthenticated(null)))
                .isInstanceOf(BadCredentialsException.class);
        assertThatThrownBy(() -> provider.authenticate(ApiKeyAuthenticationToken.unauthenticated("   ")))
                .isInstanceOf(BadCredentialsException.class);
        assertThatThrownBy(() -> provider.authenticate(ApiKeyAuthenticationToken.unauthenticated("x".repeat(257))))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    @DisplayName("Supports only ApiKeyAuthenticationToken and erases credentials properly")
    void supportsAndErasesCredentials() {
        assertThat(provider.supports(ApiKeyAuthenticationToken.class)).isTrue();
        assertThat(provider.supports(UsernamePasswordAuthenticationToken.class)).isFalse();

        ApiKeyAuthenticationToken token = ApiKeyAuthenticationToken.unauthenticated("secret");
        assertThat(token.getCredentials()).isEqualTo("secret");
        token.eraseCredentials();
        assertThat(token.getCredentials()).isNull();
    }

    private static Map<String, ApiKeyProperties.Client> clients() {
        Map<String, ApiKeyProperties.Client> clients = new LinkedHashMap<>();
        clients.put("intergalactic-committee", new ApiKeyProperties.Client(COMMITTEE_SHA256, Set.of("COMMITTEE", "AUDITOR")));
        clients.put("auditor", new ApiKeyProperties.Client(AUDITOR_SHA256, null));
        clients.put("disabled-client", new ApiKeyProperties.Client("", Set.of("ADMIN")));
        clients.put("missing-hash", new ApiKeyProperties.Client(null, Set.of("ADMIN")));
        return clients;
    }
}
