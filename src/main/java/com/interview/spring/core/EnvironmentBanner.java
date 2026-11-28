package com.interview.spring.core;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * TOPIC: {@code @Profile} - beans that exist only when a profile is active.
 * Active profile is set in application.yml (spring.profiles.active=dev) or with
 * {@code --spring.profiles.active=prod}, env var SPRING_PROFILES_ACTIVE, or -Dspring.profiles.active.
 */
public interface EnvironmentBanner {

    String banner();

    @Component
    @Profile("dev")
    class DevBanner implements EnvironmentBanner {
        @Override
        public String banner() {
            return "Running with DEV beans (verbose logging, H2 console)";
        }
    }

    @Component
    @Profile("prod")
    class ProdBanner implements EnvironmentBanner {
        @Override
        public String banner() {
            return "Running with PROD beans";
        }
    }

    /** Profile expressions are supported: active when neither dev nor prod is active (e.g. "test"). */
    @Component
    @Profile("!dev & !prod")
    class DefaultBanner implements EnvironmentBanner {
        @Override
        public String banner() {
            return "Running with DEFAULT beans (no dev/prod profile active)";
        }
    }
}
