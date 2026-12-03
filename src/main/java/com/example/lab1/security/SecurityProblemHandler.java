package com.example.lab1.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;

/**
 * Renders security filter failures (401, 403, 503) in RFC 9457 ProblemDetail JSON format.
 */
@Slf4j
@RequiredArgsConstructor
public class SecurityProblemHandler
        implements AuthenticationEntryPoint, AccessDeniedHandler, AuthenticationFailureHandler {

    private static final String PROBLEM_BASE_URI = "https://cosmo-cats.market/errors/";

    private final BearerTokenAuthenticationEntryPoint bearerTokenEntryPoint = new BearerTokenAuthenticationEntryPoint();
    private final JsonMapper jsonMapper;

    public static ProblemDetail unauthorized(String instance) {
        return problem(HttpStatus.UNAUTHORIZED, "unauthorized", "Authentication required",
                "A valid bearer token or API key is required.", instance);
    }

    public static ProblemDetail forbidden(String instance) {
        return problem(HttpStatus.FORBIDDEN, "forbidden", "Access denied",
                "You do not have permission to perform this action.", instance);
    }

    public static ProblemDetail authenticationUnavailable(String instance) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "authentication-unavailable", "Authentication unavailable",
                "Access tokens cannot be checked right now. Please try again later.", instance);
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        if (exception instanceof AuthenticationServiceException) {
            log.warn("Cannot verify access token for {} {}: {}",
                    request.getMethod(), request.getRequestURI(), exception.getMessage());
            response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
            write(response, authenticationUnavailable(request.getRequestURI()));
            return;
        }
        commence(request, response, exception);
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        bearerTokenEntryPoint.commence(request, response, authException);
        write(response, unauthorized(request.getRequestURI()));
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        response.setStatus(HttpStatus.FORBIDDEN.value());
        write(response, forbidden(request.getRequestURI()));
    }

    private void write(HttpServletResponse response, ProblemDetail problem) throws IOException {
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        jsonMapper.writeValue(response.getOutputStream(), problem);
    }

    private static ProblemDetail problem(HttpStatus status, String type, String title, String detail, String instance) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(PROBLEM_BASE_URI + type));
        problem.setTitle(title);
        problem.setInstance(URI.create(instance));
        return problem;
    }
}
