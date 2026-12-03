package com.example.lab1.featuretoggle;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Reads all {@code feature.<key>.enabled} properties from the Spring {@link Environment}
 * (application.properties, profiles, environment variables, CLI arguments) into an immutable map.
 */
@Slf4j
@Configuration
public class FeatureToggleConfig {

    private static final String FEATURE_PREFIX = "feature";

    @Bean
    public FeatureFlags featureFlags(Environment environment) {
        Map<String, FeatureFlag> boundFlags = Binder.get(environment)
                .bind(FEATURE_PREFIX, Bindable.mapOf(String.class, FeatureFlag.class))
                .orElse(Map.of());

        Map<String, Boolean> rawMap = boundFlags.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().enabled()));

        FeatureFlags featureFlags = new FeatureFlags(rawMap);
        log.info("Bound feature toggles: {}", featureFlags.enabledByKey());
        return featureFlags;
    }

    record FeatureFlag(boolean enabled) {
    }

    /**
     * Normalized immutable view of {@code feature.<key>.enabled} flags.
     * Accepts camelCase, kebab-case, snake_case, and flat lowercase forms identically.
     */
    public record FeatureFlags(Map<String, Boolean> enabledByKey) {

        public FeatureFlags {
            enabledByKey = (enabledByKey == null ? Map.<String, Boolean>of() : enabledByKey)
                    .entrySet().stream()
                    .collect(Collectors.toUnmodifiableMap(
                            entry -> normalize(entry.getKey()),
                            Map.Entry::getValue,
                            FeatureFlags::sameValueOrFail));
        }

        private static Boolean sameValueOrFail(Boolean first, Boolean second) {
            if (!first.equals(second)) {
                throw new IllegalStateException(
                        "Conflicting values configured for the same feature toggle under different spellings");
            }
            return first;
        }

        public boolean contains(String key) {
            return enabledByKey.containsKey(normalize(key));
        }

        public boolean isEnabled(String key) {
            return enabledByKey.getOrDefault(normalize(key), false);
        }

        public static String normalize(String key) {
            if (key == null) {
                return "";
            }
            return key.replace("-", "").replace("_", "").toLowerCase(Locale.ROOT);
        }
    }
}
