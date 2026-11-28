package com.interview.spring.async;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * TOPIC: {@code @Scheduled} (enabled by @EnableScheduling on the main class).
 * <ul>
 *   <li>fixedRate: start every N ms (measured from the previous START)</li>
 *   <li>fixedDelay: wait N ms after the previous run FINISHES</li>
 *   <li>cron: "sec min hour day month weekday", e.g. "0 0 2 * * MON-FRI"</li>
 * </ul>
 * By default all scheduled jobs share ONE thread (spring.task.scheduling.pool.size to change).
 * In a cluster every instance runs the job - use ShedLock / Quartz for "run once" semantics.
 */
@Component
public class ScheduledJobs {

    private static final Logger log = LoggerFactory.getLogger(ScheduledJobs.class);
    private final AtomicInteger heartbeatCount = new AtomicInteger();
    private final AtomicReference<String> lastRun = new AtomicReference<>("never");

    @Scheduled(fixedRate = 10_000, initialDelay = 2_000)
    public void heartbeat() {
        int count = heartbeatCount.incrementAndGet();
        lastRun.set(LocalDateTime.now() + " on " + Thread.currentThread().getName());
        log.debug("heartbeat #{}", count);
    }

    @Scheduled(cron = "0 0 2 * * *")             // every day at 02:00
    public void nightlyCleanup() {
        log.info("nightly cleanup job ran");
    }

    public int heartbeatCount() {
        return heartbeatCount.get();
    }

    public String lastRun() {
        return lastRun.get();
    }
}
