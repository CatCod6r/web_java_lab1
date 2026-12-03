package com.example.lab1.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("AccountController Unit Tests")
class AccountControllerTest {

    private final AccountController controller = new AccountController();

    @Test
    @DisplayName("Extracts login, name, and avatarUrl from GitHub OAuth2User")
    void mapsOAuth2UserAttributes() {
        OAuth2User user = new DefaultOAuth2User(
                List.of(),
                Map.of("login", "octocat", "name", "Mona Lisa", "avatar_url", "https://avatars.example/octocat"),
                "login");

        var dto = controller.getAccount(user);

        assertThat(dto.login()).isEqualTo("octocat");
        assertThat(dto.name()).isEqualTo("Mona Lisa");
        assertThat(dto.avatarUrl()).isEqualTo("https://avatars.example/octocat");
    }
}
