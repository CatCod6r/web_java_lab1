package com.example.lab1.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("SecurityProblemHandler Unit Tests")
class SecurityProblemHandlerTest {

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final SecurityProblemHandler handler = new SecurityProblemHandler(jsonMapper);
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/reports/top-selling");
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @Test
    @DisplayName("Writes RFC 9457 401 problem detail with Bearer challenge without leaking internal details")
    void writes401Problem() throws Exception {
        handler.commence(request, response, new BadCredentialsException("Internal failure detail"));

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getHeader(HttpHeaders.WWW_AUTHENTICATE)).startsWith("Bearer");
        assertThat(response.getContentType()).isEqualTo("application/problem+json");
        JsonNode problem = jsonMapper.readTree(response.getContentAsString());
        assertThat(problem.get("type").asText()).isEqualTo("https://cosmo-cats.market/errors/unauthorized");
        assertThat(problem.get("title").asText()).isEqualTo("Authentication required");
        assertThat(problem.get("status").asInt()).isEqualTo(401);
        assertThat(problem.get("detail").asText()).isEqualTo("A valid bearer token or API key is required.");
        assertThat(problem.get("instance").asText()).isEqualTo("/api/reports/top-selling");
    }

    @Test
    @DisplayName("Writes RFC 9457 403 problem detail on AccessDeniedException")
    void writes403Problem() throws Exception {
        handler.handle(request, response, new AccessDeniedException("Denied"));

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentType()).isEqualTo("application/problem+json");
        JsonNode problem = jsonMapper.readTree(response.getContentAsString());
        assertThat(problem.get("type").asText()).isEqualTo("https://cosmo-cats.market/errors/forbidden");
        assertThat(problem.get("title").asText()).isEqualTo("Access denied");
        assertThat(problem.get("status").asInt()).isEqualTo(403);
        assertThat(problem.get("detail").asText()).isEqualTo("You do not have permission to perform this action.");
        assertThat(problem.get("instance").asText()).isEqualTo("/api/reports/top-selling");
    }

    @Test
    @DisplayName("Writes RFC 9457 503 problem detail on AuthenticationServiceException")
    void writes503ProblemOnServiceException() throws Exception {
        handler.onAuthenticationFailure(request, response, new AuthenticationServiceException("JWKS unreachable"));

        assertThat(response.getStatus()).isEqualTo(503);
        assertThat(response.getContentType()).isEqualTo("application/problem+json");
        JsonNode problem = jsonMapper.readTree(response.getContentAsString());
        assertThat(problem.get("type").asText()).isEqualTo("https://cosmo-cats.market/errors/authentication-unavailable");
        assertThat(problem.get("title").asText()).isEqualTo("Authentication unavailable");
        assertThat(problem.get("status").asInt()).isEqualTo(503);
        assertThat(problem.get("instance").asText()).isEqualTo("/api/reports/top-selling");
    }

    @Test
    @DisplayName("Delegates non-service AuthenticationException in onAuthenticationFailure to 401 handler")
    void delegatesBadCredentialsOnAuthenticationFailureTo401() throws Exception {
        handler.onAuthenticationFailure(request, response, new BadCredentialsException("Expired"));

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getHeader(HttpHeaders.WWW_AUTHENTICATE)).startsWith("Bearer");
    }
}
