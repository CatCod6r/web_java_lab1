package com.example.lab1.repository;

import com.example.lab1.domain.Order;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.Session;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public class OrderRepositoryCustomImpl implements OrderRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Optional<Order> findByNaturalId(String orderNumber) {
        Session session = entityManager.unwrap(Session.class);
        return session.byNaturalId(Order.class)
                .using("orderNumber", orderNumber)
                .loadOptional();
    }
}
