package com.interview.spring.aop;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * TOPIC: custom annotation used as an AOP pointcut. Any Spring bean method annotated with it is timed by
 * {@link LoggingAspect}. (Works only on calls that go THROUGH the Spring proxy - not on self-invocation.)
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface LogExecutionTime {
}
