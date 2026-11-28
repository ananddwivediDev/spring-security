package com.interview.spring.core;

import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * TOPIC: bean scopes.
 * <ul>
 *   <li>singleton (default) - one instance per ApplicationContext</li>
 *   <li>prototype - a NEW instance every time it is requested from the container</li>
 *   <li>request / session / application - web scopes (one per HTTP request / session / ServletContext)</li>
 * </ul>
 */
public final class ScopedBeans {

    private ScopedBeans() {
    }

    private static final AtomicInteger PROTOTYPE_COUNTER = new AtomicInteger();

    /** Default scope: singleton. Every injection point gets the same object. */
    @Component
    public static class SingletonBean {
        private final String id = UUID.randomUUID().toString().substring(0, 8);

        public String id() {
            return id;
        }
    }

    /**
     * Prototype: new instance per lookup. Injecting it into a singleton only happens ONCE (classic interview
     * trap) - use ObjectProvider / Provider / @Lookup to get a fresh instance each time.
     */
    @Component
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    public static class PrototypeBean {
        private final int instanceNumber = PROTOTYPE_COUNTER.incrementAndGet();

        public int instanceNumber() {
            return instanceNumber;
        }
    }

    /**
     * Request scope: one instance per HTTP request. Spring injects a CGLIB scoped PROXY into singletons,
     * which resolves the real object for the current request on every method call.
     */
    @Component
    @RequestScope
    public static class RequestContextBean {
        private final String requestId = UUID.randomUUID().toString().substring(0, 8);

        public String requestId() {
            return requestId;
        }
    }
}
