# Spring Boot & Spring Security: Interview Preparation Lab

A **hands-on Spring Boot 3 project** that demonstrates every major interview topic in running code, plus a **detailed Q&A guide** for each topic.
Read the answer, open the linked class, call the endpoint, see the behaviour.

- **Spring Boot 3.3 · Java 17 · Maven · H2 in-memory DB** (no database to install)
- **Spring Security 6** with database users, BCrypt, HTTP Basic **and** JWT, URL + method security
- **Swagger UI** to try every endpoint from the browser
- **~200 interview questions** in [`docs/`](docs) and **35+ automated tests** proving the behaviour

---

## 1. Quick start

### Requirements
| Tool | Version |
|---|---|
| JDK | **17 or newer** (`java -version`) |
| Maven | 3.8+, **or** just use IntelliJ (it bundles Maven) |
| IDE | IntelliJ IDEA (Community is enough) / VS Code / Eclipse |

### Run from IntelliJ
1. Open the `spring-security` folder. When IntelliJ shows **"Maven build script found"**, click **Load** (or right-click `pom.xml` → *Add as Maven Project*). Wait for the dependencies to download.
2. *File → Project Structure → Project*: SDK **17**.
3. Open `src/main/java/com/interview/spring/SpringInterviewApplication.java` and click ▶ next to `main`.
4. When the console prints `Spring Boot Interview Lab is running`, open <http://localhost:8080/swagger-ui.html>.

### Run from the command line
Start the app (dev profile, the default):
```bash
mvn spring-boot:run
```
Start with the prod profile:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=prod
```
Run all tests:
```bash
mvn test
```
Build a runnable jar:
```bash
mvn package
java -jar target/spring-boot-interview-1.0.0.jar
```
> In IntelliJ you can click the green ▶ next to each command above, or use the **Maven** tool window → Lifecycle → test.

### Useful URLs
| URL | What |
|---|---|
| <http://localhost:8080/swagger-ui.html> | **Swagger UI**: try every endpoint. Click **Authorize** for protected ones |
| <http://localhost:8080/h2-console> | DB browser. JDBC URL `jdbc:h2:mem:interviewdb`, user `sa`, empty password |
| <http://localhost:8080/actuator/health> | health check (public) |
| <http://localhost:8080/actuator> | all actuator endpoints (login as admin) |

### Users (seeded at startup by [`DataSeeder`](src/main/java/com/interview/spring/data/DataSeeder.java))
| Username | Password | Roles |
|---|---|---|
| `admin` | `admin123` | ADMIN, USER |
| `user` | `user123` | USER |

---

## 2. Topic index: concept → code → interview Q&A → try it

| # | Topic | Main code | Interview Q&A | Try it |
|---|---|---|---|---|
| 1 | **IoC, DI, beans, @Primary/@Qualifier, scopes, lifecycle, BeanPostProcessor, events, profiles, @ConfigurationProperties** | [`core/`](src/main/java/com/interview/spring/core) | [01-spring-core-ioc-di.md](docs/01-spring-core-ioc-di.md) | `GET /api/core/greet?lang=hi`, `/api/core/scopes`, `/api/core/lifecycle`, `/api/core/config`, `/api/core/beans`, `POST /api/core/events/orders` |
| 2 | **Spring Boot internals**: auto-configuration, starters, conditions, property precedence, startup | [`SpringInterviewApplication`](src/main/java/com/interview/spring/SpringInterviewApplication.java), [`application.yml`](src/main/resources/application.yml), [`FeatureToggleService`](src/main/java/com/interview/spring/core/FeatureToggleService.java) | [02-spring-boot-fundamentals.md](docs/02-spring-boot-fundamentals.md) | `GET /actuator/conditions` (admin) |
| 3 | **REST API**, DTOs, validation, custom validator, ProblemDetail errors, pagination, filters vs interceptors, CORS, RestClient | [`web/`](src/main/java/com/interview/spring/web) | [03-rest-api-validation-exceptions.md](docs/03-rest-api-validation-exceptions.md) | `/api/v1/employees?page=0&size=5&sort=salary,desc` |
| 4 | **Spring Data JPA**: entities, relationships, derived/JPQL/native queries, projections, N+1, auditing, optimistic locking | [`data/`](src/main/java/com/interview/spring/data) | [04-spring-data-jpa.md](docs/04-spring-data-jpa.md) | `/api/v1/employees/search?q=ra`, `/api/demo/jpa/n-plus-one` |
| 5 | **Transactions**: rollback rules, propagation, self-invocation trap | [`TransactionDemoService`](src/main/java/com/interview/spring/data/service/TransactionDemoService.java) | [05-transactions.md](docs/05-transactions.md) | `POST /api/demo/tx/{scenario}` |
| 6 | **Spring Security**: filter chain, UserDetailsService, BCrypt, Basic auth, **JWT**, roles, `@PreAuthorize`/`@PostAuthorize`/`@Secured`/`@RolesAllowed`, CSRF, CORS, OAuth2 | [`security/`](src/main/java/com/interview/spring/security) | [06-spring-security-jwt.md](docs/06-spring-security-jwt.md) | `POST /api/auth/login`, `GET /api/auth/me`, `/api/admin/**`, `/api/method-security/**` |
| 7 | **AOP**: aspects, advice types, pointcuts, proxies | [`aop/`](src/main/java/com/interview/spring/aop) | [07-aop.md](docs/07-aop.md) | `GET /api/demo/aop/stats` |
| 8 | **Caching, @Async, @Scheduled** | [`cache/`](src/main/java/com/interview/spring/cache), [`async/`](src/main/java/com/interview/spring/async) | [08-caching-async-scheduling.md](docs/08-caching-async-scheduling.md) | `/api/demo/cache/square/12` (twice), `/api/demo/async/reports`, `/api/demo/scheduling` |
| 9 | **Actuator & observability**: custom health, info, metrics, correlation id | [`actuator/`](src/main/java/com/interview/spring/actuator) | [09-actuator-observability.md](docs/09-actuator-observability.md) | `/actuator/health`, `/actuator/metrics` (admin) |
| 10 | **Testing**: unit, `@DataJpaTest`, `@SpringBootTest` + MockMvc, security tests | [`src/test`](src/test/java/com/interview/spring) | [10-testing.md](docs/10-testing.md) | `mvn test` |
| 11 | **Microservices & Spring Cloud** (theory) | – | [11-microservices-spring-cloud.md](docs/11-microservices-spring-cloud.md) | – |
| 12 | **Scenario / tricky questions** | links to all of the above | [12-scenario-and-tricky-questions.md](docs/12-scenario-and-tricky-questions.md) | – |

---

## 3. Hands-on walkthrough (about 30 minutes)

Use **Swagger UI**, or the `curl` commands below (Git Bash / macOS / Linux; in PowerShell use `curl.exe`).

**Step 1: Core concepts (public)**
```bash
curl "http://localhost:8080/api/core/greet?name=Asha&lang=hi"   # @Qualifier vs @Primary
curl http://localhost:8080/api/core/scopes                      # call twice: singleton vs prototype vs request
curl http://localhost:8080/api/core/lifecycle                   # order of lifecycle callbacks
curl http://localhost:8080/api/core/config                      # profiles + @ConfigurationProperties
curl -X POST "http://localhost:8080/api/core/events/orders?amount=1500"   # events: sync, conditional, @Async
```

**Step 2: Security: 401, Basic, JWT, 403**
```bash
curl -i http://localhost:8080/api/v1/employees                         # 401 Unauthorized
curl -u user:user123 http://localhost:8080/api/v1/employees            # 200 with HTTP Basic
curl -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" \
     -d '{"username":"admin","password":"admin123"}'                   # -> {"accessToken":"eyJ..."}
TOKEN=<paste accessToken>
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/auth/me   # who am I + token claims
curl -i -u user:user123 http://localhost:8080/api/admin/stats             # 403 Forbidden (not ADMIN)
curl -i -u user:user123 http://localhost:8080/api/method-security/notes/admin   # 403 from @PostAuthorize
```

**Step 3: REST + validation + JPA**
```bash
curl -u user:user123 "http://localhost:8080/api/v1/employees?page=0&size=3&sort=salary,desc"
curl -u user:user123 "http://localhost:8080/api/v1/employees/search?q=ra"
curl -u user:user123 http://localhost:8080/api/v1/employees/by-department/Engineering/summaries   # projection
curl -i -u admin:admin123 -X POST http://localhost:8080/api/v1/employees -H "Content-Type: application/json" \
     -d '{"code":"BAD","email":"not-an-email","salary":-1}'                                       # 400 field errors
curl -i -u admin:admin123 -X POST http://localhost:8080/api/v1/employees -H "Content-Type: application/json" \
     -d '{"code":"EMP-100","name":"New Joiner","email":"new@corp.com","salary":75000,"joiningDate":"2024-05-01","departmentName":"HR"}'   # 201 + Location
curl -i -u user:user123 -X DELETE http://localhost:8080/api/v1/employees/1                        # 403 (@PreAuthorize)
```

**Step 4: Transactions, N+1, cache, async, AOP (public demos)**
```bash
curl -X POST http://localhost:8080/api/demo/tx/checkedException     # rowsThatSurvived: 1 (!)
curl -X POST http://localhost:8080/api/demo/tx/selfInvocation       # rowsThatSurvived: 1 (no proxy)
curl -X POST http://localhost:8080/api/demo/tx/requiresNew          # inner REQUIRES_NEW row survives
curl http://localhost:8080/api/demo/jpa/n-plus-one                  # 1+N statements vs 1
curl http://localhost:8080/api/demo/cache/square/12                 # ~1000 ms, run again: ~0 ms
curl http://localhost:8080/api/demo/async/reports                   # 3 x 500 ms in ~500 ms
curl http://localhost:8080/api/demo/aop/stats                       # what the aspect recorded
curl http://localhost:8080/api/demo/client/self-call                # RestClient HTTP call
```

**Step 5: Actuator**
```bash
curl http://localhost:8080/actuator/health                          # includes custom "employeeData"
curl -u admin:admin123 http://localhost:8080/actuator/metrics/http.server.requests
curl -u admin:admin123 http://localhost:8080/actuator/mappings
```

**Step 6: Profiles.** Restart with `--spring.profiles.active=prod` and call `/api/core/config` again: different banner bean, H2 console disabled.

---

## 4. Full endpoint list

| Method & path | Auth | Topic |
|---|---|---|
| `GET /api/core/greet`, `/scopes`, `/lifecycle`, `/config`, `/beans` | public | Core |
| `POST /api/core/events/orders?amount=` | public | Events |
| `POST /api/auth/login`, `POST /api/auth/register` | public | Security |
| `GET /api/auth/me` | any user | Security |
| `GET /api/admin/stats`, `/api/admin/users` | ADMIN (URL rule) | Security |
| `GET /api/method-security/user` | USER (`@PreAuthorize`) | Method security |
| `GET /api/method-security/secured-admin` | ADMIN (`@Secured`) | Method security |
| `GET /api/method-security/jsr250-admin` | ADMIN (`@RolesAllowed`) | Method security |
| `GET /api/method-security/profile/{username}` | same user or ADMIN (SpEL) | Method security |
| `GET /api/method-security/notes/{owner}` | owner only (`@PostAuthorize`) | Method security |
| `GET /api/v1/employees` (+ `?page&size&sort`) | USER/ADMIN | REST, paging |
| `GET /api/v1/employees/{id}` | USER/ADMIN | REST, caching |
| `POST /api/v1/employees` · `PUT /api/v1/employees/{id}` | ADMIN (URL rule) | REST, validation |
| `DELETE /api/v1/employees/{id}` | ADMIN (`@PreAuthorize`) | REST, method security |
| `GET /api/v1/employees/search?q=` | USER/ADMIN | JPQL |
| `GET /api/v1/employees/high-earners?min=` · `/high-earners/native?min=` | USER/ADMIN | derived vs native query |
| `GET /api/v1/employees/top3` | USER/ADMIN | derived Top/OrderBy |
| `GET /api/v1/employees/by-department/{name}` · `/{name}/summaries` | USER/ADMIN | nested property, projection |
| `POST /api/v1/employees/raise?department=&percent=` | ADMIN | `@Modifying` bulk update |
| `GET /api/v1/employees/departments` | USER/ADMIN | aggregation |
| `POST /api/demo/tx/{scenario}` | public | Transactions |
| `GET /api/demo/jpa/n-plus-one` | public | N+1 |
| `GET /api/demo/cache/square/{n}` · `DELETE /api/demo/cache/squares` | public | Caching |
| `GET /api/demo/async/reports` · `/api/demo/scheduling` | public | Async, scheduling |
| `GET /api/demo/aop/stats` | public | AOP |
| `GET /api/demo/client/self-call` | public | RestClient |
| `/actuator/health`, `/actuator/info` | public | Actuator |
| `/actuator/**` (metrics, beans, env, mappings, conditions, loggers, caches, scheduledtasks, configprops) | ADMIN | Actuator |

---

## 5. Project structure

```
spring-security/
├── pom.xml
├── README.md
├── docs/                                   <- interview Q&A per topic (01 ... 12)
└── src/
    ├── main/java/com/interview/spring/
    │   ├── SpringInterviewApplication.java  <- @SpringBootApplication, @EnableCaching/Async/Scheduling
    │   ├── core/        IoC/DI, @Primary/@Qualifier, scopes, lifecycle, BPP, profiles, conditions, properties, events
    │   ├── web/         REST controllers, DTOs, validation, exception handler, filter, interceptor, OpenAPI
    │   ├── data/        entities, repositories, services, transactions, N+1, auditing, seeder
    │   ├── security/    SecurityFilterChain, JWT, UserDetailsService, auth/admin/method-security APIs
    │   ├── aop/         custom annotation + aspect
    │   ├── cache/       @Cacheable demo
    │   ├── async/       @Async executor + service, @Scheduled jobs
    │   └── actuator/    custom HealthIndicator + InfoContributor
    ├── main/resources/  application.yml, application-dev.yml, application-prod.yml
    └── test/java/...    unit, @DataJpaTest, @SpringBootTest + MockMvc tests
```

---

## 6. Suggested study plan

| Day | Read | Do |
|---|---|---|
| 1 | 01 Core, 02 Boot | Steps 1 and 6; open `/actuator/beans` and `/actuator/conditions` |
| 2 | 03 REST, 04 JPA | Step 3; inspect tables in the H2 console; break validation on purpose |
| 3 | 05 Transactions, 07 AOP | Step 4; read `TransactionDemoServiceTest`; add your own aspect |
| 4 | 06 Security | Step 2; decode your token on jwt.io; add a new role and rule |
| 5 | 08 Cache/Async, 09 Actuator, 10 Testing | Steps 4 and 5; run `mvn test`; write a `@WebMvcTest` |
| 6 | 11 Microservices, 12 Scenarios | answer the scenarios out loud without looking |

**Exercises to extend the project:** add a `Project` entity (ManyToMany with Employee) · add refresh tokens · switch the cache to Caffeine with a TTL · add Flyway migrations · use Testcontainers PostgreSQL · add a `@TransactionalEventListener` · add Resilience4j to the RestClient call · add a `@WebMvcTest` for `EmployeeController`.

---

## 7. Troubleshooting

| Problem | Fix |
|---|---|
| Red imports in IntelliJ | Load/reload the Maven project (Maven tool window → ⟳) and set the project SDK to 17 |
| `Port 8080 already in use` | Stop the other app or set `server.port=8081` in `application.yml` |
| Browser shows a login popup | That's HTTP Basic on a protected URL: enter `user`/`user123`, or use Swagger **Authorize** |
| 401 with a JWT | The token expired (1 h) or was modified: log in again |
| H2 console blank / refused | Only available in the `dev` profile; JDBC URL must be `jdbc:h2:mem:interviewdb` |
