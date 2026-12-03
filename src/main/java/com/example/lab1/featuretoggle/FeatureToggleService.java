package com.example.lab1.featuretoggle;

import com.example.lab1.featuretoggle.FeatureToggleConfig.FeatureFlags;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Evaluates whether a given feature toggle is enabled.
 * Any missing or unconfigured feature defaults to disabled.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FeatureToggleService {

    private final FeatureFlags featureFlags;

    public boolean isEnabled(Feature feature) {
        return isEnabled(feature.key());
    }

    public boolean isEnabled(String featureName) {
        if (!featureFlags.contains(featureName)) {
            log.warn("Feature toggle '{}' is not configured; defaulting to disabled", featureName);
            return false;
        }
        return featureFlags.isEnabled(featureName);
    }
}
