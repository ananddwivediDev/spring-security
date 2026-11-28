package com.interview.spring.core;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

/**
 * {@code @Primary}: chosen when a {@link GreetingService} is injected WITHOUT a qualifier.
 * Without @Primary (or @Qualifier at the injection point) Spring fails with
 * NoUniqueBeanDefinitionException because two beans match.
 */
@Service
@Primary
public class EnglishGreetingService implements GreetingService {

    @Override
    public String greet(String name) {
        return "Hello, " + name + "!";
    }

    @Override
    public String language() {
        return "en";
    }
}
