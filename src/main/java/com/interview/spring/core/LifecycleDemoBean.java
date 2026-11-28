package com.interview.spring.core;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.BeanNameAware;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * TOPIC: bean lifecycle. Registered in {@link LifecycleConfig} with {@code @Bean(initMethod, destroyMethod)}
 * so that all callback styles are visible. GET /api/core/lifecycle returns the recorded order:
 *
 * <ol>
 *   <li>constructor</li>
 *   <li>dependency injection (setters / fields)</li>
 *   <li>Aware callbacks: BeanNameAware, ApplicationContextAware</li>
 *   <li>BeanPostProcessor#postProcessBeforeInitialization (see {@link BeanCountingPostProcessor})</li>
 *   <li>@PostConstruct</li>
 *   <li>InitializingBean#afterPropertiesSet</li>
 *   <li>custom init-method</li>
 *   <li>BeanPostProcessor#postProcessAfterInitialization (AOP proxies are created here)</li>
 *   <li>... bean in use ...  then on shutdown: @PreDestroy, DisposableBean#destroy, custom destroy-method</li>
 * </ol>
 */
public class LifecycleDemoBean implements BeanNameAware, ApplicationContextAware, InitializingBean, DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(LifecycleDemoBean.class);
    private final List<String> steps = Collections.synchronizedList(new ArrayList<>());

    public LifecycleDemoBean() {
        record("1. constructor");
    }

    @Override
    public void setBeanName(String name) {
        record("2. BeanNameAware.setBeanName(" + name + ")");
    }

    @Override
    public void setApplicationContext(ApplicationContext context) {
        record("3. ApplicationContextAware.setApplicationContext");
    }

    @PostConstruct
    public void postConstruct() {
        record("4. @PostConstruct");
    }

    @Override
    public void afterPropertiesSet() {
        record("5. InitializingBean.afterPropertiesSet");
    }

    public void customInit() {
        record("6. @Bean(initMethod = \"customInit\")");
    }

    @PreDestroy
    public void preDestroy() {
        log.info("@PreDestroy called on shutdown");
    }

    @Override
    public void destroy() {
        log.info("DisposableBean.destroy called on shutdown");
    }

    public void customDestroy() {
        log.info("custom destroy-method called on shutdown");
    }

    public List<String> steps() {
        return List.copyOf(steps);
    }

    private void record(String step) {
        steps.add(step);
        log.debug("Lifecycle: {}", step);
    }
}
