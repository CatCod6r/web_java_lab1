package com.example.lab1.security;

import com.example.lab1.controller.ProductController;
import com.example.lab1.controller.ReportController;
import com.example.lab1.dto.PagedResponse;
import com.example.lab1.dto.ProductResponseDto;
import com.example.lab1.service.OrderService;
import com.example.lab1.service.ProductService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.startsWith;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({ProductController.class, ReportController.class})
@Import(SecurityConfig.class)
@TestPropertySource(properties = {
        "application.security.api-keys.intergalactic-committee.key-sha256=91c582005df797145d5bcfe9bafd905d1bd733d9c4317fd6c6bcfbab9102c196",
        "application.security.api-keys.intergalactic-committee.roles=COMMITTEE"
})
@DisplayName("API Filter Chain Unit Tests")
class ApiSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private OrderService orderService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    @DisplayName("Anonymous call to /api/products gets 401 RFC 9457 with Bearer challenge")
    void anonymousApiCallGets401() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", startsWith("Bearer")))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/unauthorized"));
    }

    @Test
    @DisplayName("Valid JWT accesses /api/products")
    void validJwtAccessesProducts() throws Exception {
        when(productService.getPagedProducts(0, 10))
                .thenReturn(new PagedResponse<>(
                        List.of(new ProductResponseDto("1", "Star Yarn", "desc", new BigDecimal("10.00"), "Toys")),
                        0, 10, 1));

        mockMvc.perform(get("/api/products")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_COSMO_CAT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Star Yarn"));
    }

    @Test
    @DisplayName("Valid X-API-Key authenticates /api/reports/top-selling")
    void validApiKeyAccessesReports() throws Exception {
        when(orderService.getTopSellingProducts("PAID")).thenReturn(List.of());

        mockMvc.perform(get("/api/reports/top-selling")
                        .header("X-API-Key", "committee-local-key"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Unknown X-API-Key is rejected with 401")
    void wrongApiKeyGets401() throws Exception {
        mockMvc.perform(get("/api/reports/top-selling")
                        .header("X-API-Key", "wrong-key"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    @DisplayName("Sending both X-API-Key and Authorization headers gets 401")
    void bothApiKeyAndAuthorizationGets401() throws Exception {
        mockMvc.perform(get("/api/reports/top-selling")
                        .header("X-API-Key", "committee-local-key")
                        .header("Authorization", "Bearer some-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }
}
