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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductService Unit Tests")
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductMapper mapper;

    @InjectMocks
    private ProductService productService;

    @Test
    @DisplayName("getPagedProducts returns paged items within boundary")
    void getPagedProducts_returnsPagedItems_whenValidPageAndSize() {
        Category food = new Category(1L, "Food", "Food desc");
        Category toys = new Category(2L, "Toys", "Toys desc");

        Product product1 = new Product(1L, "Star Candy", "Delicious", new BigDecimal("10.00"), food);
        Product product2 = new Product(2L, "Galaxy Yarn", "Fun toy", new BigDecimal("15.00"), toys);

        ProductResponseDto dto1 = new ProductResponseDto("1", "Star Candy", "Delicious", new BigDecimal("10.00"), "Food");
        ProductResponseDto dto2 = new ProductResponseDto("2", "Galaxy Yarn", "Fun toy", new BigDecimal("15.00"), "Toys");

        Page<Product> pageResult = new PageImpl<>(List.of(product1, product2), PageRequest.of(0, 2), 2);
        when(productRepository.findAll(PageRequest.of(0, 2))).thenReturn(pageResult);
        when(mapper.toDto(product1)).thenReturn(dto1);
        when(mapper.toDto(product2)).thenReturn(dto2);

        PagedResponse<ProductResponseDto> response = productService.getPagedProducts(0, 2);

        assertNotNull(response);
        assertEquals(0, response.getPage());
        assertEquals(2, response.getSize());
        assertEquals(2, response.getTotalElements());
        assertEquals(2, response.getContent().size());
        assertEquals(dto1, response.getContent().get(0));
        assertEquals(dto2, response.getContent().get(1));

        verify(productRepository, times(1)).findAll(PageRequest.of(0, 2));
    }

    @Test
    @DisplayName("getPagedProducts returns empty content when repository is empty")
    void getPagedProducts_returnsEmptyContent_whenRepositoryIsEmpty() {
        Page<Product> emptyPage = new PageImpl<>(Collections.emptyList(), PageRequest.of(0, 10), 0);
        when(productRepository.findAll(PageRequest.of(0, 10))).thenReturn(emptyPage);

        PagedResponse<ProductResponseDto> response = productService.getPagedProducts(0, 10);

        assertNotNull(response);
        assertEquals(0, response.getPage());
        assertEquals(10, response.getSize());
        assertEquals(0, response.getTotalElements());
        assertTrue(response.getContent().isEmpty());

        verify(productRepository, times(1)).findAll(PageRequest.of(0, 10));
    }

    @Test
    @DisplayName("getById returns ProductResponseDto when product exists")
    void getById_returnsProduct_whenProductExists() {
        Category apparel = new Category(3L, "Apparel", "Apparel desc");
        Product product = new Product(123L, "Star Collar", "Cosmic collar", new BigDecimal("25.00"), apparel);
        ProductResponseDto expectedDto = new ProductResponseDto("123", "Star Collar", "Cosmic collar", new BigDecimal("25.00"), "Apparel");

        when(productRepository.findById(123L)).thenReturn(Optional.of(product));
        when(mapper.toDto(product)).thenReturn(expectedDto);

        ProductResponseDto actualDto = productService.getById("123");

        assertNotNull(actualDto);
        assertEquals(expectedDto, actualDto);
        verify(productRepository, times(1)).findById(123L);
        verify(mapper, times(1)).toDto(product);
    }

    @Test
    @DisplayName("getById throws ProductNotFoundException when product does not exist")
    void getById_throwsProductNotFoundException_whenProductDoesNotExist() {
        when(productRepository.findById(999L)).thenReturn(Optional.empty());

        ProductNotFoundException exception = assertThrows(ProductNotFoundException.class, () -> productService.getById("999"));

        assertTrue(exception.getMessage().contains("999"));
        verify(productRepository, times(1)).findById(999L);
        verify(mapper, never()).toDto(any());
    }

    @Test
    @DisplayName("getById throws ProductNotFoundException when id is invalid number")
    void getById_throwsProductNotFoundException_whenIdNotNumber() {
        ProductNotFoundException exception = assertThrows(ProductNotFoundException.class, () -> productService.getById("invalid-id"));

        assertTrue(exception.getMessage().contains("invalid-id"));
        verify(productRepository, never()).findById(any());
    }

    @Test
    @DisplayName("create successfully resolves category, saves, and returns product")
    void create_savesAndReturnsProduct() {
        CreateProductRequest request = new CreateProductRequest();
        request.setName("Galaxy Ball");
        request.setDescription("Glows in the dark");
        request.setPrice(new BigDecimal("12.99"));
        request.setCategory("Toys");

        Category category = new Category(2L, "Toys", "Toys desc");
        Product productToSave = new Product("Galaxy Ball", "Glows in the dark", new BigDecimal("12.99"), category);
        Product savedProduct = new Product(1L, "Galaxy Ball", "Glows in the dark", new BigDecimal("12.99"), category);
        ProductResponseDto expectedDto = new ProductResponseDto("1", "Galaxy Ball", "Glows in the dark", new BigDecimal("12.99"), "Toys");

        when(categoryRepository.findByName("Toys")).thenReturn(Optional.of(category));
        when(mapper.toDomain(request, category)).thenReturn(productToSave);
        when(productRepository.save(productToSave)).thenReturn(savedProduct);
        when(mapper.toDto(savedProduct)).thenReturn(expectedDto);

        ProductResponseDto actualDto = productService.create(request);

        assertNotNull(actualDto);
        assertEquals(expectedDto, actualDto);
        verify(categoryRepository, times(1)).findByName("Toys");
        verify(productRepository, times(1)).save(productToSave);
    }

    @Test
    @DisplayName("create creates new category when it does not exist")
    void create_createsNewCategory_whenMissing() {
        CreateProductRequest request = new CreateProductRequest();
        request.setName("Comet Drink");
        request.setPrice(new BigDecimal("5.00"));
        request.setCategory("Beverages");

        Category newCategory = new Category("Beverages", "Default description for Beverages");
        Category savedCategory = new Category(10L, "Beverages", "Default description for Beverages");
        Product productToSave = new Product("Comet Drink", null, new BigDecimal("5.00"), savedCategory);
        Product savedProduct = new Product(20L, "Comet Drink", null, new BigDecimal("5.00"), savedCategory);
        ProductResponseDto expectedDto = new ProductResponseDto("20", "Comet Drink", null, new BigDecimal("5.00"), "Beverages");

        when(categoryRepository.findByName("Beverages")).thenReturn(Optional.empty());
        when(categoryRepository.save(any(Category.class))).thenReturn(savedCategory);
        when(mapper.toDomain(request, savedCategory)).thenReturn(productToSave);
        when(productRepository.save(productToSave)).thenReturn(savedProduct);
        when(mapper.toDto(savedProduct)).thenReturn(expectedDto);

        ProductResponseDto actualDto = productService.create(request);

        assertNotNull(actualDto);
        assertEquals(expectedDto, actualDto);
        verify(categoryRepository, times(1)).save(any(Category.class));
    }

    @Test
    @DisplayName("delete successfully removes product when ID exists")
    void delete_removesProduct_whenIdExists() {
        when(productRepository.existsById(123L)).thenReturn(true);

        productService.delete("123");

        verify(productRepository, times(1)).deleteById(123L);
    }

    @Test
    @DisplayName("delete throws ProductNotFoundException when ID does not exist")
    void delete_throwsProductNotFoundException_whenIdDoesNotExist() {
        when(productRepository.existsById(999L)).thenReturn(false);

        ProductNotFoundException exception = assertThrows(ProductNotFoundException.class, () -> productService.delete("999"));

        assertTrue(exception.getMessage().contains("999"));
        verify(productRepository, never()).deleteById(any());
    }
}
