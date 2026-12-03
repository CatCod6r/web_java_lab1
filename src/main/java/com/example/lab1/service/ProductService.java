package com.example.lab1.service;

import com.example.lab1.domain.Category;
import com.example.lab1.domain.Product;
import com.example.lab1.dto.CreateProductRequest;
import com.example.lab1.dto.PagedResponse;
import com.example.lab1.dto.ProductResponseDto;
import com.example.lab1.exception.ProductNotFoundException;
import com.example.lab1.mapper.ProductMapper;
import com.example.lab1.repository.CategoryRepository;
import com.example.lab1.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductMapper mapper;

    public ProductService(ProductRepository productRepository,
                          CategoryRepository categoryRepository,
                          ProductMapper mapper) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.mapper = mapper;
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public PagedResponse<ProductResponseDto> getPagedProducts(int page, int size) {
        Page<Product> productPage = productRepository.findAll(PageRequest.of(page, size));
        List<ProductResponseDto> content = productPage.getContent().stream()
                .map(mapper::toDto)
                .toList();
        return new PagedResponse<>(content, page, size, productPage.getTotalElements());
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public ProductResponseDto getById(String id) {
        Long idLong = parseId(id);
        Product product = productRepository.findById(idLong)
                .orElseThrow(() -> new ProductNotFoundException(id));
        return mapper.toDto(product);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public ProductResponseDto create(CreateProductRequest request) {
        Category category = categoryRepository.findByName(request.getCategory())
                .orElseGet(() -> categoryRepository.save(new Category(request.getCategory(), "Default description for " + request.getCategory())));

        Product product = mapper.toDomain(request, category);
        Product saved = productRepository.save(product);
        return mapper.toDto(saved);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public void delete(String id) {
        Long idLong = parseId(id);
        if (!productRepository.existsById(idLong)) {
            throw new ProductNotFoundException(id);
        }
        productRepository.deleteById(idLong);
    }

    private Long parseId(String id) {
        try {
            return Long.parseLong(id);
        } catch (NumberFormatException e) {
            throw new ProductNotFoundException(id);
        }
    }
}
