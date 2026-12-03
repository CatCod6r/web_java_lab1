package com.example.lab1.featuretoggle;

import com.example.lab1.featuretoggle.FeatureToggleConfig.FeatureFlags;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("FeatureToggleService Unit Tests")
class FeatureToggleServiceTest {

    private final FeatureToggleService service = new FeatureToggleService(new FeatureFlags(Map.of(
            "cosmoCats", true,
            "kittyProducts", false)));

    @Test
    @DisplayName("Reads enabled/disabled status by Feature enum")
    void readsFlagsByFeatureEnum() {
        assertThat(service.isEnabled(Feature.COSMO_CATS)).isTrue();
        assertThat(service.isEnabled(Feature.KITTY_PRODUCTS)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"cosmoCats", "cosmo-cats", "COSMO_CATS", "cosmocats"})
    @DisplayName("Accepts camelCase, kebab-case, snake_case, and flat feature names")
    void acceptsAllSpellings(String name) {
        assertThat(service.isEnabled(name)).isTrue();
    }

    @Test
    @DisplayName("Unconfigured or unknown feature defaults to disabled")
    void unknownFeatureIsDisabled() {
        assertThat(service.isEnabled("teleport")).isFalse();
    }

    @Test
    @DisplayName("Empty configuration disables all features")
    void emptyConfigDisablesAll() {
        FeatureToggleService empty = new FeatureToggleService(new FeatureFlags(Map.of()));

        assertThat(empty.isEnabled(Feature.COSMO_CATS)).isFalse();
        assertThat(empty.isEnabled(Feature.KITTY_PRODUCTS)).isFalse();
    }
}
