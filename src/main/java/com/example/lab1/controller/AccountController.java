package com.example.lab1.controller;

import com.example.lab1.dto.AccountResponseDto;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Browser endpoint outside {@code /api/**} displaying the GitHub account details
 * of the currently signed-in OAuth 2.0 user.
 */
@RestController
@RequestMapping("/account")
@Profile("!no-auth")
public class AccountController {

    @GetMapping
    public AccountResponseDto getAccount(@AuthenticationPrincipal OAuth2User oauth2User) {
        return new AccountResponseDto(
                oauth2User.getAttribute("login"),
                oauth2User.getAttribute("name"),
                oauth2User.getAttribute("avatar_url")
        );
    }
}
