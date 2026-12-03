package com.example.lab1.featuretoggle;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;

/**
 * Aspect intercepting calls to methods or classes annotated with {@link FeatureToggle}.
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class FeatureToggleAspect {

    private final FeatureToggleService featureToggleService;

    @Around("@annotation(com.example.lab1.featuretoggle.FeatureToggle)"
            + " || @within(com.example.lab1.featuretoggle.FeatureToggle)")
    public Object checkFeature(ProceedingJoinPoint joinPoint) throws Throwable {
        Feature feature = resolveFeature(joinPoint);
        if (!featureToggleService.isEnabled(feature)) {
            log.info("Blocked call to {} because feature '{}' is disabled",
                    joinPoint.getSignature().toShortString(), feature.key());
            throw new FeatureNotAvailableException(feature);
        }
        return joinPoint.proceed();
    }

    private static Feature resolveFeature(ProceedingJoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        FeatureToggle toggle = AnnotatedElementUtils.findMergedAnnotation(signature.getMethod(), FeatureToggle.class);
        if (toggle == null && joinPoint.getTarget() != null) {
            toggle = AnnotatedElementUtils.findMergedAnnotation(joinPoint.getTarget().getClass(), FeatureToggle.class);
        }
        if (toggle == null) {
            throw new IllegalStateException(
                    "Missing @FeatureToggle annotation on " + signature.toShortString());
        }
        return toggle.value();
    }
}
