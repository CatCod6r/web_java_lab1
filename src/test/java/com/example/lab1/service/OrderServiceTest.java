package com.example.lab1.service;

import com.example.lab1.domain.Category;
import com.example.lab1.domain.Order;
import com.example.lab1.domain.Product;
import com.example.lab1.dto.TopSellingProductProjection;
import com.example.lab1.exception.ProductNotFoundException;
import com.example.lab1.repository.OrderRepository;
import com.example.lab1.repository.ProductRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderService Unit Tests")
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private OrderService orderService;

    @Test
    @DisplayName("createOrder builds items, calculates total and saves")
    void createOrder_success() {
        Category cat = new Category(1L, "Toys", "Toys");
        Product product = new Product(10L, "Star Ball", "Desc", new BigDecimal("15.00"), cat);
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));

        Order saved = new Order(1L, "ORD-123", "cat@space.io", "NEW", new BigDecimal("30.00"), OffsetDateTime.now());
        when(orderRepository.save(any(Order.class))).thenReturn(saved);

        Order result = orderService.createOrder("ORD-123", "cat@space.io", "NEW",
                List.of(new OrderService.OrderItemRequest(10L, 2)));

        assertNotNull(result);
        assertEquals("ORD-123", result.getOrderNumber());
        verify(orderRepository).save(any(Order.class));
    }

    @Test
    @DisplayName("createOrder throws exception when product not found")
    void createOrder_productNotFound() {
        when(productRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () ->
                orderService.createOrder("ORD-123", "cat@space.io", "NEW",
                        List.of(new OrderService.OrderItemRequest(999L, 1))));
    }

    @Test
    @DisplayName("getOrderById returns order when found")
    void getOrderById_found() {
        Order order = new Order(1L, "ORD-1", "user@test.com", "PAID", new BigDecimal("50.00"), OffsetDateTime.now());
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        Order result = orderService.getOrderById(1L);
        assertEquals("ORD-1", result.getOrderNumber());
    }

    @Test
    @DisplayName("getOrderById throws exception when missing")
    void getOrderById_missing() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> orderService.getOrderById(99L));
    }

    @Test
    @DisplayName("getOrderByNaturalId returns order when found")
    void getOrderByNaturalId_found() {
        Order order = new Order(1L, "NAT-1", "user@test.com", "PAID", new BigDecimal("50.00"), OffsetDateTime.now());
        when(orderRepository.findByNaturalId("NAT-1")).thenReturn(Optional.of(order));

        Order result = orderService.getOrderByNaturalId("NAT-1");
        assertEquals("NAT-1", result.getOrderNumber());
    }

    @Test
    @DisplayName("getOrderByNaturalId throws exception when missing")
    void getOrderByNaturalId_missing() {
        when(orderRepository.findByNaturalId("MISSING")).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> orderService.getOrderByNaturalId("MISSING"));
    }

    @Test
    @DisplayName("getAllOrders returns list")
    void getAllOrders_returnsList() {
        when(orderRepository.findAll()).thenReturn(List.of(mock(Order.class), mock(Order.class)));

        List<Order> list = orderService.getAllOrders();
        assertEquals(2, list.size());
    }

    @Test
    @DisplayName("updateOrderStatus updates and saves")
    void updateOrderStatus_success() {
        Order order = new Order(1L, "ORD-1", "cat@space.org", "PENDING", new BigDecimal("10.00"), OffsetDateTime.now());
        when(orderRepository.findByNaturalId("ORD-1")).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);

        Order updated = orderService.updateOrderStatus("ORD-1", "SHIPPED");
        assertEquals("SHIPPED", updated.getStatus());
    }

    @Test
    @DisplayName("deleteOrder deletes when exists")
    void deleteOrder_success() {
        when(orderRepository.existsById(1L)).thenReturn(true);

        orderService.deleteOrder(1L);
        verify(orderRepository, times(1)).deleteById(1L);
    }

    @Test
    @DisplayName("deleteOrder throws exception when missing")
    void deleteOrder_missing() {
        when(orderRepository.existsById(99L)).thenReturn(false);

        assertThrows(NoSuchElementException.class, () -> orderService.deleteOrder(99L));
    }

    @Test
    @DisplayName("getTopSellingProducts delegates to repository projection query")
    void getTopSellingProducts_delegates() {
        TopSellingProductProjection proj = mock(TopSellingProductProjection.class);
        when(orderRepository.findTopSellingProducts("DELIVERED")).thenReturn(List.of(proj));

        List<TopSellingProductProjection> result = orderService.getTopSellingProducts("DELIVERED");
        assertEquals(1, result.size());
        assertEquals(proj, result.get(0));
    }
}
