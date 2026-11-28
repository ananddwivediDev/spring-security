package com.interview.spring.core;

/**
 * TOPIC: programming to an interface + multiple implementations of one bean type.
 * See {@link EnglishGreetingService} (@Primary) and {@link HindiGreetingService} (@Qualifier).
 */
public interface GreetingService {

    String greet(String name);

    String language();
}
