package com.example.lab1.mapper;

import com.example.lab1.domain.Category;
import com.example.lab1.domain.Product;
import com.example.lab1.dto.CreateProductRequest;
import com.example.lab1.dto.ProductResponseDto;
import org.springframework.stereotype.Component;

@Component
public class ProductMapper {

    public Product toDomain(CreateProductRequest request) {
        if (request == null) return null;
        Category category = request.getCategory() != null ? new Category(request.getCategory(), null) : null;
        return toDomain(request, category);
    }

    public Product toDomain(CreateProductRequest request, Category category) {
        if (request == null) return null;
        return new Product(
                request.getName(),
                request.getDescription(),
                request.getPrice(),
                category
        );
    }

    public ProductResponseDto toDto(Product product) {
        if (product == null) return null;
        String idStr = product.getId() != null ? String.valueOf(product.getId()) : null;
        String categoryName = product.getCategory() != null ? product.getCategory().getName() : null;
        return new ProductResponseDto(
                idStr,
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                categoryName
        );
    }
}
