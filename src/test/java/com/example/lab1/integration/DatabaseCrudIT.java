package com.example.lab1.integration;

import com.example.lab1.AbstractDatabaseIT;
import com.example.lab1.domain.Category;
import com.example.lab1.domain.Order;
import com.example.lab1.domain.OrderItem;
import com.example.lab1.domain.Product;
import com.example.lab1.dto.TopSellingProductProjection;
import com.example.lab1.repository.CategoryRepository;
import com.example.lab1.repository.OrderRepository;
import com.example.lab1.repository.ProductRepository;
import com.example.lab1.service.CategoryService;
import com.example.lab1.service.OrderService;
import com.example.lab1.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("PostgreSQL Database Integration Tests with Testcontainers")
class DatabaseCrudIT extends AbstractDatabaseIT {

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private ProductService productService;

    @Autowired
    private OrderService orderService;

    @BeforeEach
    void cleanUp() {
        orderRepository.deleteAll();
        productRepository.deleteAll();
        categoryRepository.deleteAll();
    }

    @Test
    @DisplayName("Category CRUD: Create, read, update, delete via repository and service")
    void categoryCrud() {
        Category saved = categoryService.createCategory("Cosmic Toys", "Fun space items");
        assertNotNull(saved.getId());

        Category found = categoryService.getCategoryById(saved.getId());
        assertEquals("Cosmic Toys", found.getName());

        Category updated = categoryService.updateCategory(saved.getId(), "Cosmic Toys V2", "Updated desc");
        assertEquals("Cosmic Toys V2", updated.getName());

        categoryService.deleteCategory(saved.getId());
        assertFalse(categoryRepository.existsById(saved.getId()));
    }

    @Test
    @DisplayName("Product CRUD: Link to Category, save and retrieve")
    void productCrud() {
        Category category = categoryRepository.save(new Category("Catnip", "Intergalactic catnip"));

        Product product = new Product("Supernova Mint", "Potent herb", new BigDecimal("14.99"), category);
        Product saved = productRepository.save(product);

        assertNotNull(saved.getId());
        Optional<Product> found = productRepository.findById(saved.getId());
        assertTrue(found.isPresent());
        assertEquals("Supernova Mint", found.get().getName());
        assertEquals("Catnip", found.get().getCategory().getName());

        List<Product> inCategory = productRepository.findByCategoryName("Catnip");
        assertEquals(1, inCategory.size());

        productService.delete(String.valueOf(saved.getId()));
        assertFalse(productRepository.existsById(saved.getId()));
    }

    @Test
    @DisplayName("Liquibase Unique Constraint: Cannot add products with same name in same category")
    void uniqueConstraint_sameNameInSameCategory_throwsException() {
        Category category = categoryRepository.save(new Category("Space Gear", "Suits and helmets"));

        Product p1 = new Product("Star Helmet", "Breathable helmet", new BigDecimal("99.00"), category);
        productRepository.saveAndFlush(p1);

        Product p2 = new Product("Star Helmet", "Duplicate helmet", new BigDecimal("120.00"), category);
        assertThrows(DataIntegrityViolationException.class, () -> {
            productRepository.saveAndFlush(p2);
        });
    }

    @Test
    @DisplayName("Liquibase Unique Constraint: Allowed to have same product name in DIFFERENT categories")
    void allowedSameProductNameInDifferentCategories() {
        Category cat1 = categoryRepository.save(new Category("Apparel", "Clothing"));
        Category cat2 = categoryRepository.save(new Category("Memorabilia", "Collectibles"));

        Product p1 = new Product("Galaxy Badge", "Wearable patch", new BigDecimal("5.00"), cat1);
        Product p2 = new Product("Galaxy Badge", "Collectible coin", new BigDecimal("15.00"), cat2);

        productRepository.saveAndFlush(p1);
        productRepository.saveAndFlush(p2);

        assertEquals(2, productRepository.findAll().size());
    }

    @Test
    @DisplayName("Natural ID: Retrieve Order by @NaturalId orderNumber")
    void orderNaturalIdLookup() {
        Category cat = categoryRepository.save(new Category("Food", "Nutritional packs"));
        Product product = productRepository.save(new Product("Astro Salmon", "Fresh dried fish", new BigDecimal("8.50"), cat));

        String naturalOrderNumber = "ORD-GALAXY-2026-X";
        Order order = new Order(naturalOrderNumber, "cosmo.cat@intergalactic.space", "PAID", new BigDecimal("17.00"), OffsetDateTime.now());
        OrderItem item = new OrderItem(product, 2, new BigDecimal("8.50"));
        order.addItem(item);

        orderRepository.save(order);

        // Verify retrieval by Natural ID via Hibernate NaturalId API
        Optional<Order> naturalIdOrder = orderRepository.findByNaturalId(naturalOrderNumber);
        assertTrue(naturalIdOrder.isPresent(), "Order should be retrieved using Natural ID");
        assertEquals("cosmo.cat@intergalactic.space", naturalIdOrder.get().getCustomerEmail());
        assertEquals(1, naturalIdOrder.get().getItems().size());
        assertEquals("Astro Salmon", naturalIdOrder.get().getItems().get(0).getProduct().getName());

        // Verify lookup through service
        Order foundViaService = orderService.getOrderByNaturalId(naturalOrderNumber);
        assertEquals("PAID", foundViaService.getStatus());
    }

    @Test
    @DisplayName("Projections & Custom JPQL Query: Top selling products with WHERE and ORDER BY")
    void projectionsAndCustomQuery_topSellingProductsReport() {
        Category toys = categoryRepository.save(new Category("Laser Toys", "Pointer devices"));
        Category treats = categoryRepository.save(new Category("Gourmet", "Space snacks"));

        Product p1 = productRepository.save(new Product("Photon Pointer", "Red light", new BigDecimal("12.00"), toys));
        Product p2 = productRepository.save(new Product("Plasma Fish", "Crispy snack", new BigDecimal("7.00"), treats));
        Product p3 = productRepository.save(new Product("Comet Ball", "Glowing ball", new BigDecimal("4.00"), toys));

        // Order 1 (COMPLETED): 5 units of p1, 2 units of p2
        Order o1 = new Order("ORD-001", "pilot@ship.org", "COMPLETED", new BigDecimal("74.00"), OffsetDateTime.now());
        o1.addItem(new OrderItem(p1, 5, p1.getPrice()));
        o1.addItem(new OrderItem(p2, 2, p2.getPrice()));
        orderRepository.save(o1);

        // Order 2 (COMPLETED): 10 units of p2, 1 unit of p3
        Order o2 = new Order("ORD-002", "captain@ship.org", "COMPLETED", new BigDecimal("74.00"), OffsetDateTime.now());
        o2.addItem(new OrderItem(p2, 10, p2.getPrice()));
        o2.addItem(new OrderItem(p3, 1, p3.getPrice()));
        orderRepository.save(o2);

        // Order 3 (CANCELLED): 20 units of p3 - should be filtered out by WHERE o.status = 'COMPLETED'
        Order o3 = new Order("ORD-003", "rogue@ship.org", "CANCELLED", new BigDecimal("80.00"), OffsetDateTime.now());
        o3.addItem(new OrderItem(p3, 20, p3.getPrice()));
        orderRepository.save(o3);

        // Call the projection query
        List<TopSellingProductProjection> report = orderService.getTopSellingProducts("COMPLETED");

        assertNotNull(report);
        assertEquals(3, report.size());

        // Ranked 1: p2 ("Plasma Fish") with 2 + 10 = 12 total units sold
        TopSellingProductProjection topRank = report.get(0);
        assertEquals("Plasma Fish", topRank.getProductName());
        assertEquals("Gourmet", topRank.getCategoryName());
        assertEquals(12L, topRank.getTotalQuantitySold());

        // Ranked 2: p1 ("Photon Pointer") with 5 units sold
        TopSellingProductProjection secondRank = report.get(1);
        assertEquals("Photon Pointer", secondRank.getProductName());
        assertEquals("Laser Toys", secondRank.getCategoryName());
        assertEquals(5L, secondRank.getTotalQuantitySold());

        // Ranked 3: p3 ("Comet Ball") with 1 unit sold (cancelled order excluded)
        TopSellingProductProjection thirdRank = report.get(2);
        assertEquals("Comet Ball", thirdRank.getProductName());
        assertEquals("Laser Toys", thirdRank.getCategoryName());
        assertEquals(1L, thirdRank.getTotalQuantitySold());
    }
}
