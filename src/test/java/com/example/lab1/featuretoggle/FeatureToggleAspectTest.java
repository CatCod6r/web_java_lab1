package com.example.lab1.featuretoggle;

import com.example.lab1.dto.CosmoCatDto;
import com.example.lab1.featuretoggle.FeatureToggleConfig.FeatureFlags;
import com.example.lab1.service.CosmoCatService;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("FeatureToggleAspect Unit Tests")
class FeatureToggleAspectTest {

    private static CosmoCatService proxiedCosmoCatService(Map<String, Boolean> flags) {
        FeatureToggleService toggleService = new FeatureToggleService(new FeatureFlags(flags));
        AspectJProxyFactory factory = new AspectJProxyFactory(new CosmoCatService());
        factory.addAspect(new FeatureToggleAspect(toggleService));
        return factory.getProxy();
    }

    @Test
    @DisplayName("Proceeds when feature is enabled")
    void proceedsWhenFeatureEnabled() {
        CosmoCatService service = proxiedCosmoCatService(Map.of("cosmoCats", true));

        assertThat(service.getCosmoCats())
                .hasSize(3)
                .extracting(CosmoCatDto::name)
                .contains("Captain Whiskers");
    }

    @Test
    @DisplayName("Throws FeatureNotAvailableException and skips method body when feature is disabled")
    void throwsAndSkipsMethodBodyWhenFeatureDisabled() {
        AtomicBoolean executed = new AtomicBoolean(false);
        TrackedService target = new TrackedService(executed);

        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.addAspect(new FeatureToggleAspect(new FeatureToggleService(new FeatureFlags(Map.of()))));
        TrackedService proxy = factory.getProxy();

        assertThatThrownBy(proxy::classProtectedMethod)
                .isInstanceOf(FeatureNotAvailableException.class)
                .hasMessage("Feature 'kittyProducts' is not available")
                .extracting(ex -> ((FeatureNotAvailableException) ex).getFeature())
                .isEqualTo(Feature.KITTY_PRODUCTS);

        assertThat(executed).isFalse();
    }

    @Test
    @DisplayName("Method-level @FeatureToggle overrides class-level @FeatureToggle")
    void methodAnnotationOverridesClassAnnotation() {
        AtomicBoolean executed = new AtomicBoolean(false);
        TrackedService target = new TrackedService(executed);

        FeatureToggleService toggleService = new FeatureToggleService(new FeatureFlags(Map.of(
                "cosmoCats", true,
                "kittyProducts", false)));

        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.addAspect(new FeatureToggleAspect(toggleService));
        TrackedService proxy = factory.getProxy();

        assertThat(proxy.methodWithOverride()).isEqualTo("ok");
        assertThat(executed).isTrue();
    }

    @Test
    @DisplayName("Proceeds on class-level @FeatureToggle when feature is enabled")
    void proceedsOnClassAnnotationWhenEnabled() {
        AtomicBoolean executed = new AtomicBoolean(false);
        TrackedService target = new TrackedService(executed);

        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.addAspect(new FeatureToggleAspect(new FeatureToggleService(new FeatureFlags(Map.of("kittyProducts", true)))));
        TrackedService proxy = factory.getProxy();

        assertThat(proxy.classProtectedMethod()).isEqualTo("kitty");
        assertThat(executed).isTrue();
    }

    @Test
    @DisplayName("Throws IllegalStateException if advice runs on a join point without @FeatureToggle")
    void throwsIllegalStateExceptionWhenAnnotationMissing() throws NoSuchMethodException {
        FeatureToggleAspect aspect = new FeatureToggleAspect(new FeatureToggleService(new FeatureFlags(Map.of())));
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getMethod()).thenReturn(Object.class.getMethod("toString"));
        when(signature.toShortString()).thenReturn("Object.toString()");
        when(joinPoint.getTarget()).thenReturn(null);

        assertThatThrownBy(() -> aspect.checkFeature(joinPoint))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Missing @FeatureToggle annotation");
    }

    @FeatureToggle(Feature.KITTY_PRODUCTS)
    static class TrackedService {
        private final AtomicBoolean executed;

        TrackedService(AtomicBoolean executed) {
            this.executed = executed;
        }

        public String classProtectedMethod() {
            executed.set(true);
            return "kitty";
        }

        @FeatureToggle(Feature.COSMO_CATS)
        public String methodWithOverride() {
            executed.set(true);
            return "ok";
        }
    }
}
