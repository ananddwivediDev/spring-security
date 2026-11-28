package com.interview.spring.core;

import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.ConcurrentSkipListSet;

/**
 * TOPIC: BeanPostProcessor - a hook called for EVERY bean before and after initialisation.
 * Spring itself uses BPPs for @Autowired, @PostConstruct, @Async, AOP proxies, @Transactional, etc.
 * This one simply records which of OUR beans were created (GET /api/core/beans).
 */
@Component
public class BeanCountingPostProcessor implements BeanPostProcessor {

    private final Set<String> ourBeans = new ConcurrentSkipListSet<>();

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        String className = bean.getClass().getName();
        if (className.startsWith("com.interview.spring")) {
            ourBeans.add(beanName);
        }
        return bean;   // could also return a wrapper / proxy here
    }

    public Set<String> ourBeans() {
        return Set.copyOf(ourBeans);
    }
}
