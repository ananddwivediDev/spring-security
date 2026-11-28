# 11 · Microservices with Spring Boot & Spring Cloud (theory)

This project is a single service, so this page covers the theory that comes up in senior and microservices interviews, with snippets.

---

### Q1. Monolith vs microservices?
| Monolith | Microservices |
|---|---|
| one deployable, shared DB | many small services, each owns its data |
| simple to develop, test and deploy at first | independent deploy and scale, team autonomy, tech freedom |
| scaling = whole app | scale the hot service only |
| one failure can take everything down | needs resilience (timeouts, circuit breakers) |
| in-process calls | network calls: latency, partial failure, distributed transactions, observability needs |
Start with a well-modularised monolith; split when team or scale pressures justify it.

### Q2. Key Spring Cloud components?
| Concern | Spring Cloud / ecosystem |
|---|---|
| Service discovery | **Eureka** (`@EnableEurekaServer`), Consul, Kubernetes services |
| API gateway | **Spring Cloud Gateway** (routing, auth, rate limiting, filters) |
| Central config | **Spring Cloud Config Server** (git-backed), Vault for secrets, Kubernetes ConfigMaps |
| Declarative HTTP client | **OpenFeign** `@FeignClient`, or `@HttpExchange` interfaces |
| Client-side load balancing | Spring Cloud LoadBalancer (`@LoadBalanced RestClient.Builder`) |
| Resilience | **Resilience4j**: circuit breaker, retry, rate limiter, bulkhead, time limiter |
| Messaging | Spring Cloud Stream, Spring for Apache **Kafka**, RabbitMQ |
| Tracing | Micrometer Tracing + Zipkin/Jaeger (Sleuth before Boot 3) |
| Auth | Spring Authorization Server / Keycloak + OAuth2 resource servers |

### Q3. How does service discovery work?
Each service registers its host and port with a registry (Eureka) and sends heartbeats. Clients ask the registry for instances of `inventory-service` and load-balance across them. On Kubernetes, the platform's DNS and Services usually replace Eureka.

### Q4. What does an API gateway do?
It's the single entry point: routing (`/orders/** → order-service`), authentication and token relay, rate limiting, CORS, request/response transformation, aggregation, and canary routing.
```yaml
spring.cloud.gateway.routes:
  - id: orders
    uri: lb://order-service
    predicates: [ Path=/orders/** ]
    filters: [ StripPrefix=0, name: CircuitBreaker ]
```

### Q5. Circuit breaker states?
**CLOSED** (normal; failures counted) → failure rate above threshold → **OPEN** (calls fail fast and the fallback is used) → after a wait → **HALF_OPEN** (a few trial calls) → success returns to CLOSED; failure returns to OPEN.
```java
@CircuitBreaker(name = "inventory", fallbackMethod = "fallback")
@Retry(name = "inventory")
public Stock check(String sku) { return inventoryClient.get(sku); }
public Stock fallback(String sku, Throwable t) { return Stock.unknown(sku); }
```
Always combine it with **timeouts**. Retries must target idempotent operations and use backoff.

### Q6. Feign client example?
```java
@FeignClient(name = "inventory-service")
interface InventoryClient {
  @GetMapping("/api/stock/{sku}") Stock get(@PathVariable("sku") String sku);
}
```

### Q7. How do you handle data consistency across services?
Database per service, plus the **Saga** pattern (orchestration via a coordinator, or choreography via events), compensating transactions, the **Outbox** pattern (write the event to an outbox table in the same local transaction; a relay publishes it to Kafka), idempotent consumers, and eventual consistency.

### Q8. Synchronous vs asynchronous communication?
REST/gRPC (simple, request/response, temporal coupling) vs messaging with Kafka/RabbitMQ (decoupled, resilient, eventual consistency, needs idempotency and ordering considerations).

### Q9. Kafka basics often asked with Spring Boot?
Topic → partitions (ordering only within a partition, key-based partitioning) → consumer groups (one consumer per partition per group) → offsets (committed manually or automatically) → retention. In Spring: `KafkaTemplate.send(topic, key, value)`, `@KafkaListener(topics = "orders", groupId = "billing")`, error handlers with dead-letter topics, idempotent producers, exactly-once with transactions.

### Q10. Configuration management?
Externalise everything (12-factor). Config Server or Kubernetes ConfigMaps for settings, Vault or Secrets for credentials, `@RefreshScope` + `/actuator/refresh` (or Spring Cloud Bus) to reload at runtime.

### Q11. How do you deploy Spring Boot?
A fat jar → Docker image (`mvn spring-boot:build-image` uses Cloud Native Buildpacks, or a layered-jar Dockerfile) → Kubernetes Deployment with liveness/readiness probes on Actuator, resource limits, HPA autoscaling, ConfigMaps/Secrets, and graceful shutdown.

### Q12. Distributed tracing: how are traces correlated?
Each request gets a **trace id**, and each hop a **span id**. They're propagated in headers (W3C `traceparent`), added to log MDC, and exported to Zipkin or Jaeger to view the whole call tree and latency per hop.

### Q13. Twelve-factor app highlights?
One codebase, explicit dependencies, config in the environment, backing services as attached resources, build/release/run separation, stateless processes, port binding, concurrency via processes, disposability (fast start, graceful stop), dev/prod parity, logs as event streams, and admin processes as one-off tasks.

### Q14. Rate limiting?
At the gateway (`RequestRateLimiter` with Redis, token bucket), or in-service with Resilience4j `@RateLimiter` or Bucket4j. Return `429 Too Many Requests` with `Retry-After`.
