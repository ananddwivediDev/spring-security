# 12 · Scenario-Based & Tricky Questions (with answers)

Quick-fire questions interviewers use to check real experience. Each one links back to code you can run in this project.

---

**1. Your `@Transactional` method threw an exception but the data was still saved. Why?**
Either it was a **checked** exception (no rollback by default), the exception was caught inside the method, or the method was called via `this.` (self-invocation, so no proxy). Demo: `POST /api/demo/tx/checkedException` and `/selfInvocation`.

**2. `@Cacheable`/`@Async` "does nothing". Why?**
Self-invocation, a non-public method, the bean created with `new`, or the `@EnableCaching`/`@EnableAsync` annotation missing.

**3. The app fails with `NoUniqueBeanDefinitionException`.**
Two beans implement the same type. Use `@Primary`, `@Qualifier`, or inject a `List<>`. Demo: `GreetingService`.

**4. `LazyInitializationException` in a controller after disabling OSIV.**
Map to DTOs inside the `@Transactional` service, or fetch the association with JOIN FETCH / `@EntityGraph`. Demo: `EmployeeService#toResponse`.

**5. An endpoint is slow, and the logs show hundreds of similar SELECTs.**
The N+1 problem. Fix with fetch joins, entity graphs or batch fetching, and confirm with Hibernate statistics. Demo: `/api/demo/jpa/n-plus-one`.

**6. You get 403 on POST from a browser app, but GET works.**
CSRF protection is enabled (session/cookie auth) and no CSRF token was sent. Or CORS preflight fails: configure CORS in the security chain.

**7. You get 401 on every request after adding Spring Security.**
Boot auto-creates a user `user` with a random password printed in the logs, and secures everything. Define your own `UserDetailsService` and `SecurityFilterChain` (as here).

**8. Two instances of a service both run the nightly `@Scheduled` job.**
Expected: each instance has its own scheduler. Use ShedLock or Quartz clustering.

**9. A user's JWT must be revoked immediately (account compromised).**
Keep access tokens short-lived, add a deny-list by `jti` or by user (checked in a custom `JwtValidator`), or store a token version per user and compare it with a claim. Revoke refresh tokens.

**10. Two users update the same record at the same time; one change is lost.**
Optimistic locking with `@Version` → `409 Conflict` → the client reloads and retries. Demo: PUT an employee and watch `version`.

**11. How do you run different beans in dev and prod?**
Use `@Profile` + `application-{profile}.yml`. Demo: `EnvironmentBanner`, `GET /api/core/config`.

**12. How do you make a feature switchable without code changes?**
`@ConditionalOnProperty` or a feature-flag service. Demo: `FeatureToggleService` (set `app.features.audit-banner=false`).

**13. Where do you keep secrets such as the DB password and JWT key?**
Not in git. Use environment variables (`APP_JWT_SECRET`), Vault, Kubernetes Secrets, or a cloud secret manager. `@ConfigurationProperties` validation stops the app starting with a weak key.

**14. Bean creation fails with a circular dependency between A and B.**
Redesign (extract a common service, or use events). As a workaround, put `@Lazy` on one constructor parameter.

**15. The API returns a 500 with a stack trace for a missing record.**
Throw a domain exception and map it in `@RestControllerAdvice` to 404 `ProblemDetail`. Never leak stack traces (`server.error.include-stacktrace=never`).

**16. Memory keeps growing in production.**
Take a heap dump (`/actuator/heapdump`) and analyse it with Eclipse MAT. Usual suspects: unbounded caches (`ConcurrentMapCache`), `ThreadLocal` not cleared (the MDC in `RequestIdFilter` is cleared in `finally`), a huge persistence context in batch jobs (flush and clear periodically), and static collections.

**17. Bulk insert of 1 million rows is slow with JPA.**
Use `hibernate.jdbc.batch_size`, `order_inserts=true`, a SEQUENCE id (IDENTITY disables JDBC batching), flush and clear every N entities, or use `JdbcTemplate.batchUpdate` / COPY.

**18. How do you call a slow external API without blocking request threads for too long?**
Set timeouts on `RestClient`, add a circuit breaker and retry with Resilience4j, use `@Async`/`CompletableFuture` for parallel calls (demo: `/api/demo/async/reports`), or use virtual threads (Java 21).

**19. How do you log a request id across all log lines of a request?**
A filter puts it in the MDC, and the log pattern includes `%X{requestId}`. Demo: `RequestIdFilter`. In microservices, use Micrometer Tracing trace ids.

**20. What is the difference between `@Component` scanning failing and the bean not being created?**
Check that the package is under the main class package, the annotation is present, no `@Profile`/condition excluded it (`/actuator/conditions`), and no exclude filter applies. `/actuator/beans` lists every bean.

**21. Singleton bean holding a `List` field updated by requests: is that a problem?**
Yes. Singletons are shared by all request threads, which causes race conditions. Keep them stateless or use concurrent structures.

**22. What happens when you add `@EnableWebMvc` to a Boot app?**
It disables Boot's MVC auto-configuration (message converters, static resources, formatters). Use `WebMvcConfigurer` instead (see `WebConfig`).

**23. How do you validate a `@RequestParam`?**
Put `@Validated` on the controller class and constraints on the parameter (`@Min(1) int percent`). Since Spring 6.1, built-in method validation can also apply.

**24. How do you return different status codes from the same endpoint?**
Return `ResponseEntity`, or throw exceptions mapped by `@RestControllerAdvice`.

**25. How do you implement soft delete?**
A `deleted` flag + Hibernate `@SQLDelete(sql = "update ... set deleted = true where id=?")` + `@SQLRestriction("deleted = false")` (Hibernate 6.3+; formerly `@Where`).
