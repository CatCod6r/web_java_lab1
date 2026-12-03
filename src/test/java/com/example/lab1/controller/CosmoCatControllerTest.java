package com.example.lab1.controller;

import com.example.lab1.dto.CosmoCatDto;
import com.example.lab1.dto.KittyProductDto;
import com.example.lab1.exception.GlobalExceptionHandler;
import com.example.lab1.featuretoggle.Feature;
import com.example.lab1.featuretoggle.FeatureNotAvailableException;
import com.example.lab1.service.CosmoCatService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("CosmoCatController Unit Tests")
class CosmoCatControllerTest {

    @Mock
    private CosmoCatService cosmoCatService;

    @InjectMocks
    private CosmoCatController cosmoCatController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(cosmoCatController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /api/cosmo-cats returns 200 OK with space cats when enabled")
    void getCosmoCatsReturnsOk() throws Exception {
        when(cosmoCatService.getCosmoCats())
                .thenReturn(List.of(new CosmoCatDto("Captain Whiskers", "Mars", "Navigator")));

        mockMvc.perform(get("/api/cosmo-cats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Captain Whiskers"))
                .andExpect(jsonPath("$[0].homePlanet").value("Mars"));
    }

    @Test
    @DisplayName("GET /api/cosmo-cats/kitty-products returns 200 OK when enabled")
    void getKittyProductsReturnsOk() throws Exception {
        when(cosmoCatService.getKittyProducts())
                .thenReturn(List.of(new KittyProductDto("Starter Star Ball", "0-6 months")));

        mockMvc.perform(get("/api/cosmo-cats/kitty-products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Starter Star Ball"))
                .andExpect(jsonPath("$[0].ageGroup").value("0-6 months"));
    }

    @Test
    @DisplayName("Returns 404 ProblemDetail (RFC 9457) when feature is disabled")
    void disabledFeatureReturns404ProblemDetail() throws Exception {
        when(cosmoCatService.getKittyProducts())
                .thenThrow(new FeatureNotAvailableException(Feature.KITTY_PRODUCTS));

        mockMvc.perform(get("/api/cosmo-cats/kitty-products"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/feature-not-available"))
                .andExpect(jsonPath("$.title").value("Feature not available"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Feature 'kittyProducts' is not available"))
                .andExpect(jsonPath("$.instance").value("/api/cosmo-cats/kitty-products"));
    }
}
