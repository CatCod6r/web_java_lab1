package com.example.lab1.integration;

import com.example.lab1.AbstractDatabaseIT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestPropertySource(properties = {
        "feature.cosmoCats.enabled=false",
        "feature.kittyProducts.enabled=true"
})
@DisplayName("Switched Feature Toggles Integration Tests")
class SwitchedFeatureTogglesIT extends AbstractDatabaseIT {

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
    @DisplayName("GET /api/cosmo-cats returns 404 RFC 9457 when overridden to false")
    void cosmoCatsEndpointDisabledWhenSwitched() throws Exception {
        mockMvc.perform(get("/api/cosmo-cats"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/feature-not-available"))
                .andExpect(jsonPath("$.title").value("Feature not available"))
                .andExpect(jsonPath("$.detail").value("Feature 'cosmoCats' is not available"))
                .andExpect(jsonPath("$.instance").value("/api/cosmo-cats"));
    }

    @Test
    @DisplayName("GET /api/cosmo-cats/kitty-products returns 200 OK when overridden to true")
    void kittyProductsEndpointEnabledWhenSwitched() throws Exception {
        mockMvc.perform(get("/api/cosmo-cats/kitty-products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Starter Star Ball"));
    }
}
