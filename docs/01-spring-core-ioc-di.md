# 01 · Spring Core: IoC, DI, Beans, Scopes, Lifecycle, Events

**Code:** [`core/`](../src/main/java/com/interview/spring/core) · **Try it:** `GET /api/core/greet`, `/api/core/scopes`, `/api/core/lifecycle`, `/api/core/beans`, `POST /api/core/events/orders` (all public)

---

### Q1. What is Inversion of Control (IoC) and Dependency Injection (DI)?
**IoC** means the framework, not your code, creates objects and wires them together. **DI** is how Spring does IoC: a class *declares* what it needs (constructor parameters) and the container *injects* it.

```java
// Without DI: tight coupling, hard to test
class OrderService { private final PaymentClient client = new StripeClient(); }

// With DI: depend on an abstraction, the container supplies the implementation
@Service
class OrderService {
    private final PaymentClient client;
    OrderService(PaymentClient client) { this.client = client; }   // no @Autowired needed (single constructor)
}
```
Benefits: loose coupling, easy unit testing (pass mocks), swap implementations by configuration, the container manages lifecycle.

### Q2. BeanFactory vs ApplicationContext?
| BeanFactory | ApplicationContext |
|---|---|
| Basic container, lazy bean creation | Extends BeanFactory; **eagerly** creates singletons at startup (fail fast) |
| No events, i18n, AOP integration | Events, `MessageSource` (i18n), `Environment`/profiles, resource loading, BeanPostProcessor auto-registration |
Spring Boot always uses an `ApplicationContext` (e.g. `AnnotationConfigServletWebServerApplicationContext`).

### Q3. Types of dependency injection? Which is best?
1. **Constructor** (recommended): dependencies are `final`, the object is never half-built, works without Spring in tests, and circular dependencies fail fast.
2. **Setter**: for optional dependencies.
3. **Field** (`@Autowired` on a field): concise, but hides dependencies, needs reflection in tests, and fields can't be `final`.

Hands-on: every class in this project uses constructor injection. See `EmployeeServiceUnitTest`, which builds the service with mocks and no Spring.

### Q4. Two beans of the same type: how does Spring choose? (`NoUniqueBeanDefinitionException`)
* `@Primary` marks the default ([`EnglishGreetingService`](../src/main/java/com/interview/spring/core/EnglishGreetingService.java)).
* `@Qualifier("hindi")` at the injection point picks a specific one ([`HindiGreetingService`](../src/main/java/com/interview/spring/core/HindiGreetingService.java)). A qualifier beats `@Primary`.
* Inject **all** of them: `List<GreetingService>` or `Map<String, GreetingService>` (key = bean name).
* As a fallback, Spring matches by the parameter name against the bean name.

Hands-on: `GET /api/core/greet?lang=hi` returns `chosenBean`, `primaryBean` and `allImplementations`.

### Q5. Stereotype annotations?
`@Component` (generic) → `@Service` (business logic), `@Repository` (DAO; also translates persistence exceptions into `DataAccessException`), `@Controller` / `@RestController` (web), `@Configuration` (bean definitions). Functionally they are all components; the specific ones add meaning and some behaviour.

### Q6. `@Component` vs `@Bean`?
`@Component` goes on **your own class** and is found by classpath scanning. `@Bean` goes on a **method** in a `@Configuration` class and is used for third-party classes or custom construction (see `LifecycleConfig#clock()`, and `SecurityConfig#passwordEncoder()`).

### Q7. Why are `@Configuration` classes proxied? (full vs lite mode)
`@Configuration` classes are CGLIB-subclassed, so calling one `@Bean` method from another returns the **same singleton** from the container. In a `@Component` class (lite mode), or with `@Configuration(proxyBeanMethods = false)`, the call is a plain Java call that creates a new object.

### Q8. Bean scopes?
| Scope | Instances |
|---|---|
| `singleton` (default) | one per ApplicationContext (**not** per JVM, unlike the GoF Singleton pattern) |
| `prototype` | new instance on every request to the container |
| `request` | one per HTTP request |
| `session` | one per HTTP session |
| `application` | one per ServletContext |
| `websocket` | one per WebSocket session |

Hands-on: call `GET /api/core/scopes` twice. The singleton id stays the same; the prototype numbers increase; the request id changes on every call but is the same twice within one call.

### Q9. A prototype bean injected into a singleton behaves like a singleton. Why, and how do you fix it?
Injection happens **once**, when the singleton is created. Fixes:
* `ObjectProvider<PrototypeBean>` → `getObject()` each time (used in `CoreConceptsController`)
* `@Lookup` method injection
* `jakarta.inject.Provider<T>`
* a scoped proxy: `@Scope(value = "prototype", proxyMode = ScopedProxyMode.TARGET_CLASS)`

### Q10. How can a request-scoped bean be injected into a singleton controller?
Spring injects a **scoped proxy** (CGLIB). Every method call on the proxy looks up the real bean for the *current* request. `@RequestScope` turns the proxy on by default. The `/api/core/scopes` response shows the proxy class name.

### Q11. Explain the bean lifecycle.
1. Instantiate (constructor) → 2. Populate properties (DI) → 3. `BeanNameAware`, `BeanFactoryAware`, `ApplicationContextAware` → 4. `BeanPostProcessor#postProcessBeforeInitialization` → 5. `@PostConstruct` → 6. `InitializingBean#afterPropertiesSet` → 7. custom `initMethod` → 8. `BeanPostProcessor#postProcessAfterInitialization` (**AOP proxies are created here**) → bean in use → on shutdown: `@PreDestroy` → `DisposableBean#destroy` → custom `destroyMethod`.

Hands-on: `GET /api/core/lifecycle` ([`LifecycleDemoBean`](../src/main/java/com/interview/spring/core/LifecycleDemoBean.java)). Stop the app to see the destroy callbacks in the console.

> Prototype beans: Spring does **not** call destroy callbacks. The container hands them over and forgets them.

### Q12. What is a BeanPostProcessor? Give real examples.
A hook that runs for every bean before and after initialisation and can modify or wrap it. Spring's own: `AutowiredAnnotationBeanPostProcessor` (`@Autowired`), `CommonAnnotationBeanPostProcessor` (`@PostConstruct`), `AnnotationAwareAspectJAutoProxyCreator` (AOP proxies for `@Transactional`, `@Async`, `@Cacheable`). See [`BeanCountingPostProcessor`](../src/main/java/com/interview/spring/core/BeanCountingPostProcessor.java).
A **BeanFactoryPostProcessor** runs earlier and modifies bean *definitions* (e.g. `PropertySourcesPlaceholderConfigurer` resolves `${...}`).

### Q13. Circular dependencies?
A → B → A. With constructor injection Spring cannot build either bean and fails with `BeanCurrentlyInCreationException`. Since **Spring Boot 2.6 circular references are prohibited by default**, even with field injection (`spring.main.allow-circular-references=false`).
Fixes: redesign (extract a third bean), use events, `@Lazy` on one constructor parameter (injects a proxy), or setter injection.

### Q14. `@Lazy`?
On a bean: create it on first use instead of at startup. On an injection point: inject a lazy proxy. Global: `spring.main.lazy-initialization=true` (faster startup, but errors show up later).

### Q15. `@Value` vs `@ConfigurationProperties`?
| `@Value("${app.name}")` | `@ConfigurationProperties(prefix = "app")` |
|---|---|
| one value, supports SpEL `#{...}` | a whole group, type-safe, record/POJO |
| no relaxed binding for complex types, no validation | relaxed binding (`audit-banner` = `auditBanner` = `AUDIT_BANNER`), `@Validated`, IDE metadata |
See [`AppProperties`](../src/main/java/com/interview/spring/core/AppProperties.java): it **fails startup** if the JWT secret is shorter than 32 characters. Hands-on: `GET /api/core/config`.

### Q16. Profiles?
`@Profile("dev")` beans and `application-dev.yml` properties load only when that profile is active. Activate it with `spring.profiles.active=prod`, `--spring.profiles.active=prod`, `-Dspring.profiles.active=prod` or the `SPRING_PROFILES_ACTIVE` env var. Expressions like `@Profile("!dev & !prod")` are supported. See [`EnvironmentBanner`](../src/main/java/com/interview/spring/core/EnvironmentBanner.java).

### Q17. Application events?
Publish with `ApplicationEventPublisher#publishEvent(anyObject)`; listen with `@EventListener`.
* Synchronous by default (same thread, same transaction).
* `@Async @EventListener` runs in another thread.
* `@TransactionalEventListener(phase = AFTER_COMMIT)` runs only if the transaction commits (e.g. send the email only after the order is saved).
* `condition = "..."` takes SpEL, and `@Order` sets the order.
Built-in events: `ContextRefreshedEvent`, `ApplicationReadyEvent`, `ContextClosedEvent`. Hands-on: `POST /api/core/events/orders?amount=1500`, then try `amount=500` (the conditional listener is skipped).

### Q18. What happens if two beans have the same name?
Spring Boot fails at startup (`spring.main.allow-bean-definition-overriding=false` by default since 2.1). Plain Spring overrides silently.

### Q19. Is a singleton bean thread-safe?
**No.** Spring does not synchronise anything. Keep singletons **stateless** (only final, injected dependencies), or use thread-safe structures (as in `OrderEventListeners`), `ThreadLocal`, or request scope.

### Q20. SpEL examples?
`@Value("#{2 * 60}")`, `@Value("#{systemProperties['user.home']}")`, `@PreAuthorize("hasRole('ADMIN')")`, `@Cacheable(key = "#p0")`, `@EventListener(condition = "#root.event.amount() > 1000")`.
