# 08 · Caching, @Async, @Scheduled

**Code:** [`SlowMathService`](../src/main/java/com/interview/spring/cache/service/SlowMathService.java), [`EmployeeService`](../src/main/java/com/interview/spring/data/service/EmployeeService.java) (`@Cacheable`/`@CachePut`/`@CacheEvict`), [`AsyncConfig`](../src/main/java/com/interview/spring/async/AsyncConfig.java), [`ReportService`](../src/main/java/com/interview/spring/async/service/ReportService.java), [`ScheduledJobs`](../src/main/java/com/interview/spring/async/ScheduledJobs.java)
**Try it:** `GET /api/demo/cache/square/12` twice (about 1000 ms, then about 0 ms) · `DELETE /api/demo/cache/squares` · `GET /api/demo/async/reports` (3 × 500 ms in about 500 ms) · `GET /api/demo/scheduling` · `GET /actuator/caches` (admin)

---

## Caching

### Q1. How does Spring caching work?
`@EnableCaching` adds a proxy around beans with cache annotations. Before the method runs, the proxy computes a key, looks in the `Cache` from the `CacheManager`, and returns the cached value if found (the method is **not** executed). Otherwise it calls the method and stores the result.

### Q2. `@Cacheable` vs `@CachePut` vs `@CacheEvict` vs `@Caching`?
* `@Cacheable`: read-through; skips the method on a hit
* `@CachePut`: **always** runs the method and updates the cache (used on update)
* `@CacheEvict(key = ...)` / `allEntries = true`: removes entries (used on delete and the bulk raise)
* `@Caching`: combines several; `@CacheConfig` sets class-level defaults

### Q3. Keys and conditions?
Default key = all parameters (`SimpleKey`). Custom: `key = "#p0"` / `"#id"` / `"#user.email"`. `condition = "#n > 10"` (decides whether to cache, evaluated before the call) and `unless = "#result < 0"` (veto after the call).

### Q4. Which cache providers? How do you switch?
Default: `ConcurrentMapCacheManager` (in-memory, no TTL, no size limit; fine for demos). Production: **Caffeine** (local, TTL and size limits), **Redis** (distributed, shared across instances), Hazelcast, Ehcache. Add the dependency and `spring.cache.type=redis` plus settings; the annotations stay the same.

### Q5. Common caching problems?
Stale data (use TTLs, evict on writes), unbounded growth (use size limits), self-invocation (no caching), caching mutable objects (callers can modify the cached copy), cache stampede (many misses at once: use `@Cacheable(sync = true)`), and serialisation for Redis (DTOs must be serialisable/JSON).

## Async

### Q6. How does `@Async` work?
`@EnableAsync` proxies the bean. Calling an `@Async` method submits it to a `TaskExecutor` and returns immediately with `void`, `Future` or **`CompletableFuture`**. Hands-on: three 500 ms reports finish in about 500 ms, on threads named `async-*`.

### Q7. Rules and pitfalls?
* Must be called through the proxy (no self-invocation) and should be public.
* Configure a **bounded** `ThreadPoolTaskExecutor` (core, max, queue). Old Boot versions used `SimpleAsyncTaskExecutor`, which created a new thread per call.
* Exceptions in `void` methods go to `AsyncUncaughtExceptionHandler`; with `CompletableFuture` they surface on `join()/get()`.
* The SecurityContext, MDC and transaction are **not** propagated to the new thread (use `TaskDecorator`).
* The async method runs in its **own** transaction if it is `@Transactional`.

### Q8. `CompletableFuture` composition?
`thenApply`, `thenCompose`, `thenCombine`, `allOf(...).join()` (used in the controller), `exceptionally`, `orTimeout`.

### Q9. Virtual threads in Spring Boot 3.2+ (Java 21)?
`spring.threads.virtual.enabled=true` makes Tomcat, `@Async` and scheduling use virtual threads. That's great for blocking I/O-heavy apps without tuning pools. This project targets Java 17, so it isn't enabled.

## Scheduling

### Q10. `@Scheduled` options?
`fixedRate` (from start to start), `fixedDelay` (from end to start), `initialDelay`, `cron = "0 0 2 * * *"` (sec min hour day month weekday), `zone`. Use property placeholders: `@Scheduled(cron = "${jobs.cleanup.cron}")`.

### Q11. Scheduling pitfalls?
All `@Scheduled` methods share **one thread** by default, so a slow job delays the others (`spring.task.scheduling.pool.size`). Every instance in a cluster runs the job, so use **ShedLock**, Quartz (JDBC job store) or a leader election. Exceptions are logged and the schedule continues.

### Q12. Quartz vs `@Scheduled`?
`@Scheduled` is simple and in-memory. Quartz gives persistent jobs, clustering, misfire handling and dynamic scheduling at runtime (`spring-boot-starter-quartz`).
