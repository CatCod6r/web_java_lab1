package com.example.lab1.service;

import com.example.lab1.domain.Order;
import com.example.lab1.domain.OrderItem;
import com.example.lab1.domain.Product;
import com.example.lab1.dto.TopSellingProductProjection;
import com.example.lab1.exception.ProductNotFoundException;
import com.example.lab1.repository.OrderRepository;
import com.example.lab1.repository.ProductRepository;
import org.springframework.security.access.prepost.PostAuthorize;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@Transactional
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;

    public OrderService(OrderRepository orderRepository, ProductRepository productRepository) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
    }

    @PreAuthorize("hasRole('ADMIN') or (hasRole('COSMO_CAT') and @orderAccessPolicy.isCustomer(authentication, #customerEmail))")
    public Order createOrder(String orderNumber, String customerEmail, String status, List<OrderItemRequest> itemRequests) {
        Order order = new Order(orderNumber, customerEmail, status, BigDecimal.ZERO, OffsetDateTime.now());
        BigDecimal total = BigDecimal.ZERO;

        for (OrderItemRequest itemReq : itemRequests) {
            Product product = productRepository.findById(itemReq.productId())
                    .orElseThrow(() -> new ProductNotFoundException(String.valueOf(itemReq.productId())));

            OrderItem orderItem = new OrderItem(product, itemReq.quantity(), product.getPrice());
            order.addItem(orderItem);

            BigDecimal itemTotal = product.getPrice().multiply(BigDecimal.valueOf(itemReq.quantity()));
            total = total.add(itemTotal);
        }

        order.setTotalAmount(total);
        return orderRepository.save(order);
    }

    @PostAuthorize("hasRole('ADMIN') or (hasRole('COSMO_CAT') and @orderAccessPolicy.isOrderOwner(authentication, returnObject))")
    @Transactional(readOnly = true)
    public Order getOrderById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Order not found with id: " + id));
    }

    @PostAuthorize("hasRole('ADMIN') or (hasRole('COSMO_CAT') and @orderAccessPolicy.isOrderOwner(authentication, returnObject))")
    @Transactional(readOnly = true)
    public Order getOrderByNaturalId(String orderNumber) {
        return orderRepository.findByNaturalId(orderNumber)
                .orElseThrow(() -> new NoSuchElementException("Order not found with natural ID: " + orderNumber));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    @PreAuthorize("hasRole('ADMIN')")
    public Order updateOrderStatus(String orderNumber, String newStatus) {
        Order order = getOrderByNaturalId(orderNumber);
        order.setStatus(newStatus);
        return orderRepository.save(order);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public void deleteOrder(Long id) {
        if (!orderRepository.existsById(id)) {
            throw new NoSuchElementException("Order not found with id: " + id);
        }
        orderRepository.deleteById(id);
    }

    @PreAuthorize("hasAnyRole('COMMITTEE', 'ADMIN')")
    @Transactional(readOnly = true)
    public List<TopSellingProductProjection> getTopSellingProducts(String status) {
        return orderRepository.findTopSellingProducts(status);
    }

    public record OrderItemRequest(Long productId, Integer quantity) {}
}
