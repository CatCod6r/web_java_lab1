package com.example.lab1.controller;

import com.example.lab1.dto.TopSellingProductProjection;
import com.example.lab1.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("ReportController Unit Tests")
class ReportControllerTest {

    @Mock
    private OrderService orderService;

    @InjectMocks
    private ReportController reportController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(reportController).build();
    }

    @Test
    @DisplayName("GET /api/reports/top-selling maps projections to DTO list")
    void returnsTopSellingProducts() throws Exception {
        TopSellingProductProjection projection = mock(TopSellingProductProjection.class);
        when(projection.getProductId()).thenReturn(1L);
        when(projection.getProductName()).thenReturn("Photon Pointer");
        when(projection.getCategoryName()).thenReturn("Toys");
        when(projection.getTotalQuantitySold()).thenReturn(12L);
        when(orderService.getTopSellingProducts("PAID")).thenReturn(List.of(projection));

        mockMvc.perform(get("/api/reports/top-selling"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productId").value(1))
                .andExpect(jsonPath("$[0].productName").value("Photon Pointer"))
                .andExpect(jsonPath("$[0].categoryName").value("Toys"))
                .andExpect(jsonPath("$[0].totalQuantitySold").value(12));
    }
}
