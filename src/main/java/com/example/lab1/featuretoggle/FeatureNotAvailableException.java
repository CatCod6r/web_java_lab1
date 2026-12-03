package com.example.lab1.featuretoggle;

/**
 * Thrown by {@link FeatureToggleAspect} when a method or class guarded by {@link FeatureToggle}
 * is invoked while the corresponding feature flag is disabled or missing.
 */
public class FeatureNotAvailableException extends RuntimeException {

    private final transient Feature feature;

    public FeatureNotAvailableException(Feature feature) {
        super("Feature '%s' is not available".formatted(feature.key()));
        this.feature = feature;
    }

    public Feature getFeature() {
        return feature;
    }
}
