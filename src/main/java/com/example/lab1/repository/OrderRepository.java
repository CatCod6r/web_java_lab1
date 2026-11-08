package com.example.lab1.repository;

import com.example.lab1.domain.Order;
import com.example.lab1.dto.TopSellingProductProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long>, OrderRepositoryCustom {

    Optional<Order> findByOrderNumber(String orderNumber);

    List<Order> findByCustomerEmail(String customerEmail);

    @Query("""
        SELECT 
            p.id AS productId,
            p.name AS productName,
            c.name AS categoryName,
            SUM(oi.quantity) AS totalQuantitySold
        FROM OrderItem oi
        JOIN oi.product p
        JOIN p.category c
        JOIN oi.order o
        WHERE o.status = :status
        GROUP BY p.id, p.name, c.name
        ORDER BY SUM(oi.quantity) DESC
    """)
    List<TopSellingProductProjection> findTopSellingProducts(@Param("status") String status);
}
