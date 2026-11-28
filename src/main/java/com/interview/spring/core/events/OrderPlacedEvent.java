package com.interview.spring.core.events;

import java.math.BigDecimal;

/**
 * TOPIC: application events. Since Spring 4.2 any object can be an event (no need to extend ApplicationEvent).
 */
public record OrderPlacedEvent(String orderId, BigDecimal amount) {
}
