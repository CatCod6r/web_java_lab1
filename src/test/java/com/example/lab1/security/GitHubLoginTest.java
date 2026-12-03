package com.example.lab1.security;

import com.example.lab1.controller.AccountController;
import com.example.lab1.controller.ProductController;
import com.example.lab1.service.ProductService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({AccountController.class, ProductController.class})
@Import({SecurityConfig.class, GitHubLoginTest.StubGitHubClientConfig.class})
@DisplayName("GitHub OAuth2 Browser Chain Tests")
class GitHubLoginTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    @DisplayName("Unauthenticated browser visit to /account redirects to GitHub OAuth2 login")
    void anonymousBrowserRedirectsToGitHub() throws Exception {
        mockMvc.perform(get("/account"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString("/oauth2/authorization/github")));
    }

    @Test
    @DisplayName("Logged in GitHub user can view /account profile")
    void loggedInUserViewsAccount() throws Exception {
        mockMvc.perform(get("/account")
                        .with(oauth2Login().attributes(attrs -> {
                            attrs.put("login", "spacecat");
                            attrs.put("name", "Captain Whiskers");
                            attrs.put("avatar_url", "https://avatars.example/spacecat");
                        })))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("spacecat"))
                .andExpect(jsonPath("$.name").value("Captain Whiskers"))
                .andExpect(jsonPath("$.avatarUrl").value("https://avatars.example/spacecat"));
    }

    @TestConfiguration
    static class StubGitHubClientConfig {
        @Bean
        ClientRegistrationRepository clientRegistrationRepository() {
            ClientRegistration github = ClientRegistration.withRegistrationId("github")
                    .clientId("test-id")
                    .clientSecret("test-secret")
                    .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                    .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                    .authorizationUri("https://github.com/login/oauth/authorize")
                    .tokenUri("https://github.com/login/oauth/access_token")
                    .userInfoUri("https://api.github.com/user")
                    .userNameAttributeName("login")
                    .build();
            return new InMemoryClientRegistrationRepository(github);
        }
    }
}
