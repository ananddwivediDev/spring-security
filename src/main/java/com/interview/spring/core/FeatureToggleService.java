package com.interview.spring.core;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * TOPIC: conditional beans (the mechanism behind Spring Boot auto-configuration).
 *
 * <p>This bean exists only if {@code app.features.audit-banner=true}. Set it to false in application.yml
 * and GET /api/core/beans will report the bean as missing.
 *
 * <p>Other conditions Boot uses: @ConditionalOnClass, @ConditionalOnMissingBean, @ConditionalOnBean,
 * @ConditionalOnWebApplication, @ConditionalOnExpression, @ConditionalOnResource, and custom
 * @Conditional(MyCondition.class).
 */
@Service
@ConditionalOnProperty(prefix = "app.features", name = "audit-banner", havingValue = "true")
public class FeatureToggleService {

    public String message() {
        return "Audit banner feature is ON (bean created because app.features.audit-banner=true)";
    }
}
