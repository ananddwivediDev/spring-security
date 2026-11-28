package com.interview.spring.core;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

/**
 * {@code @Qualifier("hindi")}: injected only where the injection point asks for it explicitly:
 * {@code @Qualifier("hindi") GreetingService service}. @Qualifier wins over @Primary.
 */
@Service
@Qualifier("hindi")
public class HindiGreetingService implements GreetingService {

    @Override
    public String greet(String name) {
        return "Namaste, " + name + "!";
    }

    @Override
    public String language() {
        return "hi";
    }
}
