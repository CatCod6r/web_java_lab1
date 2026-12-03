package com.example.lab1.security;

import com.example.lab1.AbstractDatabaseIT;
import com.github.tomakehurst.wiremock.client.WireMock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WithAnonymousUser
@DisplayName("Identity Provider Outage / Timeout Integration Tests")
class IdentityProviderDownIT extends AbstractDatabaseIT {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    @DisplayName("Returns 503 RFC 9457 when JWKS endpoint returns 500 or times out past 2s")
    void returns503WhenIdentityProviderFailsOrHangs() throws Exception {
        String token = DevTokens.token(List.of("ADMIN"), "admin@cosmocats.space");

        identityProvider.stubFor(WireMock.get(urlEqualTo("/.well-known/jwks.json"))
                .atPriority(1)
                .willReturn(aResponse().withStatus(500)));

        mockMvc.perform(get("/api/products")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/authentication-unavailable"))
                .andExpect(jsonPath("$.status").value(503));

        identityProvider.stubFor(WireMock.get(urlEqualTo("/.well-known/jwks.json"))
                .atPriority(1)
                .willReturn(aResponse().withFixedDelay(4000).withStatus(200)));

        mockMvc.perform(get("/api/products")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/authentication-unavailable"));
    }
}
