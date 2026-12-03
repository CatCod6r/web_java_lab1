package com.example.lab1.security;

import com.example.lab1.domain.Order;
import com.example.lab1.domain.Product;
import com.example.lab1.dto.CreateProductRequest;
import com.example.lab1.featuretoggle.FeatureToggleAspect;
import com.example.lab1.featuretoggle.FeatureToggleConfig;
import com.example.lab1.featuretoggle.FeatureToggleService;
import com.example.lab1.mapper.ProductMapper;
import com.example.lab1.repository.CategoryRepository;
import com.example.lab1.repository.OrderRepository;
import com.example.lab1.repository.ProductRepository;
import com.example.lab1.service.CategoryService;
import com.example.lab1.service.CosmoCatService;
import com.example.lab1.service.OrderService;
import com.example.lab1.service.ProductService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest(classes = MethodSecurityTest.Config.class, properties = "feature.cosmoCats.enabled=true")
@DisplayName("Method Level Security (@PreAuthorize / @PostAuthorize) Tests")
class MethodSecurityTest {

    @Configuration
    @EnableAspectJAutoProxy
    @Import({
            MethodSecurityConfig.class,
            OrderAccessPolicy.class,
            FeatureToggleConfig.class,
            FeatureToggleService.class,
            FeatureToggleAspect.class,
            ProductService.class,
            CategoryService.class,
            OrderService.class,
            CosmoCatService.class
    })
    static class Config {
    }

    @Autowired
    private ProductService productService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private CosmoCatService cosmoCatService;

    @Autowired
    private OrderAccessPolicy orderAccessPolicy;

    @MockitoBean
    private ProductRepository productRepository;

    @MockitoBean
    private CategoryRepository categoryRepository;

    @MockitoBean
    private OrderRepository orderRepository;

    @MockitoBean
    private ProductMapper productMapper;

    @Test
    @DisplayName("Anonymous caller cannot invoke protected services")
    void anonymousIsRejected() {
        assertThatThrownBy(() -> productService.getPagedProducts(0, 10))
                .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
        assertThatThrownBy(cosmoCatService::getCosmoCats)
                .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("Authenticated non-admin can read catalog and cosmo cats but cannot mutate catalog or read reports")
    void userCanReadButCannotMutateOrReadCommitteeReports() {
        when(productRepository.findAll(any(Pageable.class))).thenReturn(Page.empty());
        assertThatCode(() -> productService.getPagedProducts(0, 10)).doesNotThrowAnyException();
        assertThatCode(cosmoCatService::getCosmoCats).doesNotThrowAnyException();
        assertThatCode(categoryService::getAllCategories).doesNotThrowAnyException();

        CreateProductRequest request = new CreateProductRequest();
        assertThatThrownBy(() -> productService.create(request)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> productService.delete("1")).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> categoryService.createCategory("Toys", "desc"))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> orderService.getTopSellingProducts("PAID"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("ADMIN passes @PreAuthorize for catalog mutations, orders, and reports")
    void adminHasFullAccess() {
        when(orderRepository.findTopSellingProducts("PAID")).thenReturn(List.of());
        assertThatCode(() -> orderService.getTopSellingProducts("PAID")).doesNotThrowAnyException();
        assertThatThrownBy(() -> productService.delete("999")).isNotInstanceOf(AccessDeniedException.class);
    }

    @Test
    @WithMockUser(roles = "COMMITTEE")
    @DisplayName("COMMITTEE can access top-selling report but cannot mutate products")
    void committeeCanReadReportsOnly() {
        when(orderRepository.findTopSellingProducts("PAID")).thenReturn(List.of());
        assertThatCode(() -> orderService.getTopSellingProducts("PAID")).doesNotThrowAnyException();
        assertThatThrownBy(() -> productService.delete("1")).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("COSMO_CAT owns only orders matching JWT email claim; other cats get AccessDeniedException")
    void cosmoCatOwnershipRules() {
        Order lunaOrder = new Order("ORD-1", "luna@moon.space", "PAID", BigDecimal.TEN, OffsetDateTime.now());
        when(orderRepository.findByNaturalId("ORD-1")).thenReturn(Optional.of(lunaOrder));
        when(productRepository.findById(1L)).thenReturn(Optional.of(new Product()));

        try {
            SecurityContextHolder.getContext().setAuthentication(jwtAuth("luna@moon.space", "ROLE_COSMO_CAT"));
            assertThatCode(() -> orderService.getOrderByNaturalId("ORD-1")).doesNotThrowAnyException();

            SecurityContextHolder.getContext().setAuthentication(jwtAuth("whiskers@mars.space", "ROLE_COSMO_CAT"));
            assertThatThrownBy(() -> orderService.getOrderByNaturalId("ORD-1"))
                    .isInstanceOf(AccessDeniedException.class);
            assertThatThrownBy(() -> orderService.createOrder("ORD-2", "luna@moon.space", "PAID", List.of()))
                    .isInstanceOf(AccessDeniedException.class);

            // Token matching Luna's email WITHOUT ROLE_COSMO_CAT must be denied
            SecurityContextHolder.getContext().setAuthentication(jwtAuth("luna@moon.space", "ROLE_GUEST"));
            assertThatThrownBy(() -> orderService.getOrderByNaturalId("ORD-1"))
                    .isInstanceOf(AccessDeniedException.class);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private static Authentication jwtAuth(String email, String role) {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("email", email)
                .build();
        return new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority(role)));
    }

    @Test
    @DisplayName("OrderAccessPolicy rejects non-JWT callers, blank emails, and null orders")
    void orderAccessPolicyEdgeCases() {
        Authentication nonJwt = new TestingAuthenticationToken("committee", null, "ROLE_COMMITTEE");
        Authentication blankEmailJwt = jwtAuth("   ", "ROLE_COSMO_CAT");
        Authentication nullEmailJwt = new JwtAuthenticationToken(
                Jwt.withTokenValue("t").header("alg", "none").claim("sub", "x").build(),
                List.of(new SimpleGrantedAuthority("ROLE_COSMO_CAT")));
        Authentication validJwt = jwtAuth("LUNA@MOON.SPACE", "ROLE_COSMO_CAT");
        Order lunaOrder = new Order("ORD-1", "luna@moon.space", "PAID", BigDecimal.TEN, OffsetDateTime.now());

        assertThat(orderAccessPolicy.isCustomer(nonJwt, "luna@moon.space")).isFalse();
        assertThat(orderAccessPolicy.isCustomer(validJwt, null)).isFalse();
        assertThat(orderAccessPolicy.isCustomer(blankEmailJwt, "luna@moon.space")).isFalse();
        assertThat(orderAccessPolicy.isCustomer(nullEmailJwt, "luna@moon.space")).isFalse();
        assertThat(orderAccessPolicy.isOrderOwner(validJwt, null)).isFalse();
        assertThat(orderAccessPolicy.isOrderOwner(validJwt, lunaOrder)).isTrue();
    }
}
