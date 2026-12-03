package com.example.lab1.security;

import com.example.lab1.domain.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Authorization policy used from {@code @PreAuthorize} and {@code @PostAuthorize} on {@code OrderService}:
 * matches the authenticated caller's {@code email} JWT claim against order ownership.
 */
@Component("orderAccessPolicy")
public class OrderAccessPolicy {

    private static final String EMAIL_CLAIM = "email";

    public boolean isCustomer(Authentication authentication, String customerEmail) {
        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication) || customerEmail == null) {
            return false;
        }
        String email = jwtAuthentication.getToken().getClaimAsString(EMAIL_CLAIM);
        if (email == null || email.isBlank()) {
            return false;
        }
        return email.equalsIgnoreCase(customerEmail);
    }

    public boolean isOrderOwner(Authentication authentication, Order order) {
        return order != null && isCustomer(authentication, order.getCustomerEmail());
    }
}
