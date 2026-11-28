package com.interview.spring.core;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * TOPIC: Java-based configuration with {@code @Configuration} + {@code @Bean}.
 *
 * <p>Use @Bean for classes you don't own (third-party) or need custom construction / init / destroy methods.
 * {@code @Configuration} classes are CGLIB-proxied ("full mode") so calling one @Bean method from another
 * returns the SAME singleton instead of creating a new object.
 */
@Configuration
public class LifecycleConfig {

    @Bean(initMethod = "customInit", destroyMethod = "customDestroy")
    public LifecycleDemoBean lifecycleDemoBean() {
        return new LifecycleDemoBean();
    }

    /** A third-party type exposed as a bean - inject Clock instead of calling Instant.now() for testable code. */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
