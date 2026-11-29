package com.example.lab1.service;

import com.example.lab1.domain.Category;
import com.example.lab1.repository.CategoryRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("CategoryService Unit Tests")
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    @DisplayName("createCategory saves and returns new category when name is unique")
    void createCategory_success() {
        when(categoryRepository.existsByName("Food")).thenReturn(false);
        Category saved = new Category(1L, "Food", "Space food");
        when(categoryRepository.save(any(Category.class))).thenReturn(saved);

        Category result = categoryService.createCategory("Food", "Space food");

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("Food", result.getName());
        verify(categoryRepository).save(any(Category.class));
    }

    @Test
    @DisplayName("createCategory throws exception when name already exists")
    void createCategory_alreadyExists() {
        when(categoryRepository.existsByName("Food")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> categoryService.createCategory("Food", "desc"));
    }

    @Test
    @DisplayName("getCategoryById returns category when found")
    void getCategoryById_found() {
        Category cat = new Category(1L, "Toys", "Cat toys");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(cat));

        Category result = categoryService.getCategoryById(1L);
        assertEquals(cat, result);
    }

    @Test
    @DisplayName("getCategoryById throws NoSuchElementException when missing")
    void getCategoryById_notFound() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> categoryService.getCategoryById(99L));
    }

    @Test
    @DisplayName("getAllCategories returns all categories")
    void getAllCategories_returnsList() {
        List<Category> list = List.of(new Category(1L, "A", "a"), new Category(2L, "B", "b"));
        when(categoryRepository.findAll()).thenReturn(list);

        List<Category> result = categoryService.getAllCategories();
        assertEquals(2, result.size());
    }

    @Test
    @DisplayName("updateCategory updates and saves")
    void updateCategory_success() {
        Category cat = new Category(1L, "Old", "Old desc");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(cat));
        when(categoryRepository.save(cat)).thenReturn(cat);

        Category updated = categoryService.updateCategory(1L, "New", "New desc");
        assertEquals("New", updated.getName());
        assertEquals("New desc", updated.getDescription());
    }

    @Test
    @DisplayName("deleteCategory deletes when exists")
    void deleteCategory_success() {
        when(categoryRepository.existsById(1L)).thenReturn(true);

        categoryService.deleteCategory(1L);
        verify(categoryRepository, times(1)).deleteById(1L);
    }

    @Test
    @DisplayName("deleteCategory throws exception when missing")
    void deleteCategory_notFound() {
        when(categoryRepository.existsById(99L)).thenReturn(false);

        assertThrows(NoSuchElementException.class, () -> categoryService.deleteCategory(99L));
    }
}
