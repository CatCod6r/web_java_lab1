package com.example.lab1.featuretoggle;

import com.example.lab1.featuretoggle.FeatureToggleConfig.FeatureFlags;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.mock.env.MockEnvironment;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("FeatureToggleConfig Unit Tests")
class FeatureToggleConfigTest {

    private final FeatureToggleConfig config = new FeatureToggleConfig();

    @Test
    @DisplayName("Binds feature.<key>.enabled flags from Environment")
    void bindsFeatureFlagsFromEnvironment() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("feature.cosmoCats.enabled", "true")
                .withProperty("feature.kittyProducts.enabled", "false");

        FeatureFlags flags = config.featureFlags(env);

        assertThat(flags.isEnabled("cosmoCats")).isTrue();
        assertThat(flags.isEnabled("kittyProducts")).isFalse();
        assertThat(flags.contains("cosmo-cats")).isTrue();
    }

    @Test
    @DisplayName("Empty configuration produces empty disabled FeatureFlags")
    void emptyEnvironmentProducesEmptyFlags() {
        FeatureFlags flags = config.featureFlags(new MockEnvironment());

        assertThat(flags.enabledByKey()).isEmpty();
        assertThat(flags.isEnabled("cosmoCats")).isFalse();
    }

    @Test
    @DisplayName("Normalizes camelCase, kebab-case, snake_case, and flat spellings identically")
    void normalizesAllSpellings() {
        FeatureFlags flags = new FeatureFlags(Map.of("cosmoCats", true));

        assertThat(flags.isEnabled("cosmoCats")).isTrue();
        assertThat(flags.isEnabled("cosmo-cats")).isTrue();
        assertThat(flags.isEnabled("COSMO_CATS")).isTrue();
        assertThat(flags.isEnabled("cosmocats")).isTrue();
        assertThat(flags.isEnabled(null)).isFalse();
    }

    @Test
    @DisplayName("Handles null source map safely and keeps internal map unmodifiable")
    void handlesNullMapAndDefensivelyCopies() {
        FeatureFlags nullFlags = new FeatureFlags(null);
        assertThat(nullFlags.enabledByKey()).isEmpty();

        Map<String, Boolean> mutable = new HashMap<>();
        mutable.put("cosmoCats", true);
        FeatureFlags flags = new FeatureFlags(mutable);
        mutable.put("cosmoCats", false);

        assertThat(flags.isEnabled("cosmoCats")).isTrue();
        assertThatThrownBy(() -> flags.enabledByKey().put("other", true))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @DisplayName("Merges identical duplicate keys and fails on conflicting values")
    void handlesDuplicateSpellings() {
        FeatureFlags merged = new FeatureFlags(Map.of("cosmoCats", false, "cosmo_cats", false));
        assertThat(merged.enabledByKey()).containsExactly(Map.entry("cosmocats", false));

        Map<String, Boolean> conflicting = Map.of("cosmoCats", true, "cosmo-cats", false);
        assertThatThrownBy(() -> new FeatureFlags(conflicting))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Conflicting values");
    }

    @Test
    @DisplayName("Environment variable overrides lower-priority property source without duplicate key failure")
    void environmentVariableOverridesApplicationProperty() {
        StandardEnvironment env = new StandardEnvironment();
        MutablePropertySources sources = env.getPropertySources();
        sources.addLast(new MapPropertySource("applicationProps", Map.of("feature.cosmoCats.enabled", "true")));
        sources.addFirst(new SystemEnvironmentPropertySource(
                StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                Map.of("FEATURE_COSMOCATS_ENABLED", "false")));

        FeatureFlags flags = config.featureFlags(env);

        assertThat(flags.isEnabled("cosmoCats")).isFalse();
    }
}
