package com.example.lab1.security;

import com.example.lab1.security.apikey.ApiKeyAuthenticationFilter;
import com.example.lab1.security.apikey.ApiKeyAuthenticationProvider;
import com.example.lab1.security.apikey.ApiKeyProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.JwkSetUriJwtDecoderBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.ObjectPostProcessor;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Configures two separate filter chains:
 * <ul>
 *     <li>{@code /api/**}: stateless machine-to-machine &amp; client access via Bearer JWT or {@code X-API-Key}.</li>
 *     <li>All other routes ({@code /account}, etc.): stateful browser session via GitHub OAuth 2.0 login.</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
@Profile("!no-auth")
@EnableConfigurationProperties(ApiKeyProperties.class)
public class SecurityConfig {

    static final String ROLES_CLAIM = "roles";
    static final Duration IDENTITY_PROVIDER_TIMEOUT = Duration.ofSeconds(2);

    @Bean
    @Order(1)
    SecurityFilterChain apiFilterChain(HttpSecurity http, ApiKeyProperties apiKeyProperties,
                                       JsonMapper jsonMapper) {
        SecurityProblemHandler problemHandler = new SecurityProblemHandler(jsonMapper);
        ApiKeyAuthenticationFilter apiKeyFilter = new ApiKeyAuthenticationFilter(
                new ProviderManager(new ApiKeyAuthenticationProvider(apiKeyProperties)), problemHandler);

        return http.securityMatcher("/api/**")
                .authorizeHttpRequests(authorize -> authorize.anyRequest().authenticated())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(apiKeyFilter, BearerTokenAuthenticationFilter.class)
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint(problemHandler)
                        .accessDeniedHandler(problemHandler)
                        .withObjectPostProcessor(failuresHandledBy(problemHandler)))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(problemHandler)
                        .accessDeniedHandler(problemHandler))
                .build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain browserFilterChain(HttpSecurity http) {
        return http.authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated())
                .oauth2Login(Customizer.withDefaults())
                .build();
    }

    @Bean
    OAuth2TokenValidator<Jwt> expiryRequiredValidator() {
        return new JwtClaimValidator<Instant>(JwtClaimNames.EXP, Objects::nonNull);
    }

    @Bean
    JwkSetUriJwtDecoderBuilderCustomizer identityProviderTimeouts() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(IDENTITY_PROVIDER_TIMEOUT);
        requestFactory.setReadTimeout(IDENTITY_PROVIDER_TIMEOUT);
        RestTemplate restTemplate = new RestTemplate(requestFactory);
        return builder -> builder.restOperations(restTemplate);
    }

    private static ObjectPostProcessor<BearerTokenAuthenticationFilter> failuresHandledBy(
            SecurityProblemHandler problemHandler) {
        return new ObjectPostProcessor<>() {
            @Override
            public <O extends BearerTokenAuthenticationFilter> O postProcess(O filter) {
                filter.setAuthenticationFailureHandler(problemHandler);
                return filter;
            }
        };
    }

    private static JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter rolesConverter = new JwtGrantedAuthoritiesConverter();
        rolesConverter.setAuthoritiesClaimName(ROLES_CLAIM);
        rolesConverter.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(rolesConverter);
        return converter;
    }
}
