package com.interview.spring.aop;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * TOPIC: Aspect Oriented Programming (cross-cutting concerns: logging, timing, security, transactions).
 *
 * <ul>
 *   <li>Aspect = this class. Advice = the methods below. Pointcut = expression choosing join points.</li>
 *   <li>Join point in Spring AOP = a method execution on a Spring bean (proxy based: JDK dynamic proxy
 *       for interfaces, CGLIB subclass otherwise - Boot defaults to CGLIB).</li>
 *   <li>Advice types: @Before, @AfterReturning, @AfterThrowing, @After (finally), @Around.</li>
 * </ul>
 * See the recorded statistics at GET /api/aop/stats.
 */
@Aspect
@Component
public class LoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(LoggingAspect.class);

    private final Map<String, LongAdder> callCounts = new ConcurrentSkipListMap<>();
    private final Map<String, Long> lastDurationMillis = new ConcurrentHashMap<>();
    private final Map<String, String> lastErrors = new ConcurrentHashMap<>();

    /** Reusable pointcut: every public method of every class in any "service" package. */
    @Pointcut("execution(public * *(..)) && within(com.interview.spring..service..*)")
    public void serviceLayer() {
    }

    @Before("serviceLayer()")
    public void countCall(JoinPoint jp) {
        callCounts.computeIfAbsent(jp.getSignature().toShortString(), k -> new LongAdder()).increment();
    }

    /** @Around: full control - runs code before and after, and decides whether to call proceed(). */
    @Around("@annotation(com.interview.spring.aop.LogExecutionTime)")
    public Object time(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.nanoTime();
        try {
            return pjp.proceed();
        } finally {
            long millis = (System.nanoTime() - start) / 1_000_000;
            lastDurationMillis.put(pjp.getSignature().toShortString(), millis);
            log.debug("{} took {} ms", pjp.getSignature().toShortString(), millis);
        }
    }

    @AfterReturning(pointcut = "serviceLayer()", returning = "result")
    public void afterReturning(JoinPoint jp, Object result) {
        log.trace("{} returned {}", jp.getSignature().toShortString(), result);
    }

    @AfterThrowing(pointcut = "serviceLayer()", throwing = "ex")
    public void afterThrowing(JoinPoint jp, Throwable ex) {
        lastErrors.put(jp.getSignature().toShortString(), ex.getClass().getSimpleName() + ": " + ex.getMessage());
        log.debug("{} threw {}", jp.getSignature().toShortString(), ex.toString());
    }

    public Map<String, Object> stats() {
        Map<String, Long> counts = new ConcurrentSkipListMap<>();
        callCounts.forEach((k, v) -> counts.put(k, v.sum()));
        return Map.of(
                "callCounts (@Before on service layer)", counts,
                "lastDurationMillis (@Around on @LogExecutionTime)", Map.copyOf(lastDurationMillis),
                "lastErrors (@AfterThrowing)", Map.copyOf(lastErrors));
    }
}
