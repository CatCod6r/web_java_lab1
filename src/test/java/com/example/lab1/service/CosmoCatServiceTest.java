package com.example.lab1.service;

import com.example.lab1.dto.CosmoCatDto;
import com.example.lab1.featuretoggle.FeatureNotAvailableException;
import com.example.lab1.featuretoggle.FeatureToggleAspect;
import com.example.lab1.featuretoggle.FeatureToggleConfig;
import com.example.lab1.featuretoggle.FeatureToggleService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("CosmoCatService Spring AOP Context Tests")
class CosmoCatServiceTest {

    @Configuration
    @EnableAspectJAutoProxy
    static class AopTestConfig {
    }

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(
                    AopTestConfig.class,
                    FeatureToggleConfig.class,
                    FeatureToggleService.class,
                    FeatureToggleAspect.class,
                    CosmoCatService.class);

    @Test
    @DisplayName("getCosmoCats executes when cosmoCats=true and getKittyProducts throws when kittyProducts=false")
    void executesEnabledFeatureAndBlocksDisabledFeature() {
        contextRunner
                .withPropertyValues(
                        "feature.cosmoCats.enabled=true",
                        "feature.kittyProducts.enabled=false")
                .run(context -> {
                    CosmoCatService service = context.getBean(CosmoCatService.class);
                    assertThat(AopUtils.isAopProxy(service)).isTrue();

                    assertThat(service.getCosmoCats())
                            .hasSize(3)
                            .extracting(CosmoCatDto::name)
                            .containsExactly("Captain Whiskers", "Luna Purrington", "Comet Tailor");

                    assertThatThrownBy(service::getKittyProducts)
                            .isInstanceOf(FeatureNotAvailableException.class)
                            .hasMessageContaining("kittyProducts");
                });
    }

    @Test
    @DisplayName("getCosmoCats throws FeatureNotAvailableException when flag is disabled")
    void blocksGetCosmoCatsWhenDisabled() {
        contextRunner
                .withPropertyValues(
                        "feature.cosmoCats.enabled=false",
                        "feature.kittyProducts.enabled=true")
                .run(context -> {
                    CosmoCatService service = context.getBean(CosmoCatService.class);

                    assertThatThrownBy(service::getCosmoCats)
                            .isInstanceOf(FeatureNotAvailableException.class)
                            .hasMessageContaining("cosmoCats");

                    assertThat(service.getKittyProducts()).hasSize(2);
                });
    }

    @Test
    @DisplayName("All guarded methods throw when flags are completely absent from configuration")
    void blocksAllWhenFlagsMissing() {
        contextRunner.run(context -> {
            CosmoCatService service = context.getBean(CosmoCatService.class);

            assertThatThrownBy(service::getCosmoCats).isInstanceOf(FeatureNotAvailableException.class);
            assertThatThrownBy(service::getKittyProducts).isInstanceOf(FeatureNotAvailableException.class);
        });
    }
}
