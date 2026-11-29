package com.example.lab1.dto;

public interface TopSellingProductProjection {
    Long getProductId();
    String getProductName();
    String getCategoryName();
    Long getTotalQuantitySold();
}
