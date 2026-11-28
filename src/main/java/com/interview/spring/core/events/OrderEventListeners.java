package com.interview.spring.core.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * TOPIC: event listeners - loose coupling between the publisher and the listeners.
 *
 * <ul>
 *   <li>{@code @EventListener} runs SYNCHRONOUSLY in the publisher's thread (and transaction) by default.</li>
 *   <li>{@code @Async} + {@code @EventListener} runs in a separate thread.</li>
 *   <li>{@code @TransactionalEventListener} runs after commit (phase = AFTER_COMMIT by default).</li>
 *   <li>{@code @Order} controls the order of synchronous listeners.</li>
 * </ul>
 */
@Component
public class OrderEventListeners {

    private static final Logger log = LoggerFactory.getLogger(OrderEventListeners.class);
    private final List<String> received = Collections.synchronizedList(new ArrayList<>());
    private final Environment environment;

    public OrderEventListeners(Environment environment) {
        this.environment = environment;
    }

    @EventListener
    @Order(1)
    public void sendConfirmationEmail(OrderPlacedEvent event) {
        received.add("[sync  " + Thread.currentThread().getName() + "] email sent for " + event.orderId());
    }

    @EventListener(condition = "#root.event.amount() > 1000")    // SpEL condition: only big orders
    @Order(2)
    public void flagBigOrder(OrderPlacedEvent event) {
        received.add("[sync  " + Thread.currentThread().getName() + "] big order flagged: " + event.amount());
    }

    @Async
    @EventListener
    public void updateAnalytics(OrderPlacedEvent event) {
        received.add("[async " + Thread.currentThread().getName() + "] analytics updated for " + event.orderId());
    }

    /** Built-in Boot event: fired once the app is fully started. */
    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        String port = environment.getProperty("local.server.port", "8080");
        log.info("============================================================");
        log.info(" Spring Boot Interview Lab is running");
        log.info(" Swagger UI : http://localhost:{}/swagger-ui.html", port);
        log.info(" H2 console : http://localhost:{}/h2-console (dev profile)", port);
        log.info(" Users      : admin/admin123 (ADMIN)  user/user123 (USER)");
        log.info("============================================================");
    }

    public List<String> received() {
        return List.copyOf(received);
    }
}
