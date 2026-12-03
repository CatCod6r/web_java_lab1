package com.example.lab1.integration;

import com.example.lab1.AbstractDatabaseIT;
import com.example.lab1.service.CosmoCatService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Default Feature Toggles Integration Tests (application.properties)")
class DefaultFeatureTogglesIT extends AbstractDatabaseIT {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private CosmoCatService cosmoCatService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    @DisplayName("CosmoCatService is wrapped in a Spring AOP proxy")
    void serviceIsAopProxy() {
        assertThat(AopUtils.isAopProxy(cosmoCatService)).isTrue();
    }

    @Test
    @DisplayName("GET /api/cosmo-cats returns 200 OK because feature.cosmoCats.enabled=true")
    void cosmoCatsEndpointIsEnabledByDefault() throws Exception {
        mockMvc.perform(get("/api/cosmo-cats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].name").value("Captain Whiskers"));
    }

    @Test
    @DisplayName("GET /api/cosmo-cats/kitty-products returns 404 RFC 9457 because feature.kittyProducts.enabled=false")
    void kittyProductsEndpointIsDisabledByDefault() throws Exception {
        mockMvc.perform(get("/api/cosmo-cats/kitty-products"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/feature-not-available"))
                .andExpect(jsonPath("$.title").value("Feature not available"))
                .andExpect(jsonPath("$.detail").value("Feature 'kittyProducts' is not available"))
                .andExpect(jsonPath("$.instance").value("/api/cosmo-cats/kitty-products"));
    }
}
