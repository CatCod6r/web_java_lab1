package com.example.lab1.controller;

import com.example.lab1.dto.TopSellingProductDto;
import com.example.lab1.service.OrderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Analytics endpoint intended for the Intergalactic Committee ({@code COMMITTEE} or {@code ADMIN} role).
 */
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final OrderService orderService;

    public ReportController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/top-selling")
    public List<TopSellingProductDto> getTopSellingProducts(@RequestParam(defaultValue = "PAID") String status) {
        return orderService.getTopSellingProducts(status).stream()
                .map(p -> new TopSellingProductDto(
                        p.getProductId(),
                        p.getProductName(),
                        p.getCategoryName(),
                        p.getTotalQuantitySold()))
                .toList();
    }
}
