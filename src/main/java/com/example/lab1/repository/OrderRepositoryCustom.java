package com.example.lab1.repository;

import com.example.lab1.domain.Order;
import java.util.Optional;

public interface OrderRepositoryCustom {
    Optional<Order> findByNaturalId(String orderNumber);
}
