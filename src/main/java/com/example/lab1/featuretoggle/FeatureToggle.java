package com.example.lab1.featuretoggle;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a method or class as guarded by a feature flag.
 * The annotated target executes only when {@link FeatureToggleService#isEnabled(Feature)}
 * returns {@code true}; otherwise {@link FeatureToggleAspect} throws
 * {@link FeatureNotAvailableException}. Method-level annotations override class-level ones.
 */
@Documented
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface FeatureToggle {

    Feature value();
}
