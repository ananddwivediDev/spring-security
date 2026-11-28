# 09 · Actuator, Monitoring & Observability

**Code:** [`EmployeeDataHealthIndicator`](../src/main/java/com/interview/spring/actuator/EmployeeDataHealthIndicator.java), [`AppInfoContributor`](../src/main/java/com/interview/spring/actuator/AppInfoContributor.java), `management.*` in [`application.yml`](../src/main/resources/application.yml), [`RequestIdFilter`](../src/main/java/com/interview/spring/web/RequestIdFilter.java) (correlation id)
**Try it:** `/actuator/health`, `/actuator/info` (public). As admin: `/actuator/metrics`, `/actuator/metrics/http.server.requests`, `/actuator/beans`, `/actuator/env`, `/actuator/mappings`, `/actuator/conditions`, `/actuator/loggers`, `/actuator/caches`, `/actuator/scheduledtasks`, `/actuator/configprops`

---

### Q1. What is Spring Boot Actuator?
Production-ready endpoints for monitoring and managing an app: health, metrics, environment, beans, mappings, loggers, thread dump, heap dump and more. Only `health` is exposed over HTTP by default; expose more with `management.endpoints.web.exposure.include`.

### Q2. Important endpoints?
| Endpoint | Purpose |
|---|---|
| `/health` | UP/DOWN + component details (db, diskSpace, custom) |
| `/health/liveness`, `/health/readiness` | Kubernetes probes |
| `/info` | build/git/app info, custom contributors |
| `/metrics`, `/metrics/{name}` | Micrometer metrics (JVM, HTTP, DB pool, cache) |
| `/prometheus` | Prometheus scrape format (needs `micrometer-registry-prometheus`) |
| `/env`, `/configprops` | resolved properties (values masked) |
| `/beans`, `/conditions`, `/mappings` | the context, auto-config report, URL mappings |
| `/loggers` | view and **change log levels at runtime** (POST) |
| `/threaddump`, `/heapdump` | diagnostics |
| `/shutdown` | graceful shutdown (disabled by default) |

### Q3. How do you secure Actuator?
Expose only what you need, put the other endpoints behind a role (here `/actuator/**` requires ADMIN while health and info are public), optionally on a separate `management.server.port`, and set `show-details: when-authorized` in production (see `application-prod.yml`).

### Q4. How do you write a custom health check?
Implement `HealthIndicator` and return `Health.up()/down().withDetail(...)`. It appears under the bean name minus "HealthIndicator" (`employeeData`). If any component is DOWN, the overall status is DOWN, and a load balancer or Kubernetes can stop sending traffic.

### Q5. Liveness vs readiness?
**Liveness**: is the app alive? If it fails, Kubernetes restarts the pod. **Readiness**: can it serve traffic? If it fails, Kubernetes removes the pod from the load balancer (e.g. while warming up, or when a dependency is down). Don't put external dependency checks into liveness.

### Q6. Metrics with Micrometer?
Micrometer is the "SLF4J of metrics", a facade for Prometheus, Datadog, CloudWatch and others. Boot auto-instruments JVM, HTTP (`http.server.requests`), Hikari, caches, Tomcat and executors. Custom metrics: inject a `MeterRegistry` and use `Counter`, `Timer`, `Gauge`, or annotate with `@Timed` / `@Counted` (with the aspect).

### Q7. Observability: logs, metrics and traces?
* **Logs**: structured, with a **correlation id** (MDC). See `RequestIdFilter`, which adds `X-Request-Id`.
* **Metrics**: Micrometer → Prometheus → Grafana dashboards and alerts.
* **Traces**: Micrometer Tracing (replaces Spring Cloud Sleuth in Boot 3) with OpenTelemetry/Brave → Zipkin/Jaeger/Tempo. Trace and span ids propagate across services in HTTP headers (`traceparent`).

### Q8. How do you change the log level without a restart?
`POST /actuator/loggers/com.interview.spring` with `{"configuredLevel":"TRACE"}` (admin).

### Q9. Graceful shutdown?
`server.shutdown=graceful` + `spring.lifecycle.timeout-per-shutdown-phase=30s`. Tomcat stops accepting new requests and lets in-flight requests finish, then `@PreDestroy` callbacks run.

### Q10. How do you add build and git info to `/info`?
Add the `build-info` goal of `spring-boot-maven-plugin` and `git-commit-id-maven-plugin`. Boot then exposes `BuildProperties` and `GitProperties` automatically.
