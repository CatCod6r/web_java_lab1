package com.example.lab1.repository;

import com.example.lab1.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByCategoryName(String categoryName);
    Optional<Product> findByCategoryIdAndName(Long categoryId, String name);
    boolean existsByCategoryIdAndName(Long categoryId, String name);
}
