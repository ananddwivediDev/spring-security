# 10 · Testing Spring Boot Applications

**Code:** [`src/test/java`](../src/test/java/com/interview/spring)

| Test class | Type | What it shows |
|---|---|---|
| [`EmployeeServiceUnitTest`](../src/test/java/com/interview/spring/data/EmployeeServiceUnitTest.java) | pure unit test, Mockito | no Spring, `@Mock`, `@InjectMocks`, `verify(never())` |
| [`EmployeeRepositoryTest`](../src/test/java/com/interview/spring/data/EmployeeRepositoryTest.java) | `@DataJpaTest` slice | derived/JPQL/native queries, projections, paging, `@EntityGraph`, bulk update, auditing |
| [`TransactionDemoServiceTest`](../src/test/java/com/interview/spring/data/TransactionDemoServiceTest.java) | `@SpringBootTest` | rollback rules, propagation, self-invocation |
| [`SecurityAndApiIntegrationTest`](../src/test/java/com/interview/spring/SecurityAndApiIntegrationTest.java) | `@SpringBootTest` + `@AutoConfigureMockMvc` | 401/403, Basic, JWT, validation, CRUD, method security, actuator |
| [`CoreCacheAsyncTest`](../src/test/java/com/interview/spring/CoreCacheAsyncTest.java) | `@SpringBootTest` | scopes, lifecycle, properties, cache timing, `@Async`, N+1 count |

Run: `mvn test`, or right-click `src/test/java` → *Run 'All Tests'* in IntelliJ.

---

### Q1. Unit test vs integration test vs slice test?
* **Unit**: one class, dependencies mocked, no Spring. Milliseconds.
* **Slice** (`@WebMvcTest`, `@DataJpaTest`, `@JsonTest`, `@RestClientTest`, `@WebFluxTest`): loads only one layer's beans. Fast.
* **Integration** (`@SpringBootTest`): the full context, optionally a real server. Slowest, most realistic.
Test pyramid: many unit tests, fewer slice tests, few end-to-end tests.

### Q2. What does `@SpringBootTest` do? `webEnvironment` options?
It finds the `@SpringBootConfiguration`, starts the whole context and applies `application.yml`.
`MOCK` (default, use MockMvc), `RANDOM_PORT` / `DEFINED_PORT` (real Tomcat; use `TestRestTemplate`/`WebTestClient`), `NONE`.

### Q3. `@WebMvcTest`?
Loads only the MVC infrastructure: controllers, `@ControllerAdvice`, filters, `WebMvcConfigurer`, and Spring Security's auto-configuration. Services must be provided with `@MockBean` (Boot ≤ 3.3) or `@MockitoBean` (Spring 6.2 / Boot 3.4+).
```java
@WebMvcTest(EmployeeController.class)
class EmployeeControllerTest {
  @Autowired MockMvc mvc;
  @MockBean EmployeeService service;
  @Test @WithMockUser void get() throws Exception {
    when(service.findById(1L)).thenReturn(new EmployeeResponse(1L, "EMP-001", "A", "a@x", BigDecimal.TEN, LocalDate.now(), "HR", 0L));
    mvc.perform(get("/api/v1/employees/1")).andExpect(status().isOk()).andExpect(jsonPath("$.code").value("EMP-001"));
  }
}
```
(With a custom `SecurityFilterChain` you usually `@Import(SecurityConfig.class)` too, and provide its dependencies.)

### Q4. `@DataJpaTest`?
Loads JPA only (entities, repositories, `TestEntityManager`), replaces the DataSource with an embedded DB, and makes each test **transactional with rollback**. Regular `@Configuration` classes are not loaded, so `@Import(JpaAuditingConfig.class)` is used here. For a real database, use **Testcontainers** with `@AutoConfigureTestDatabase(replace = NONE)` and `@ServiceConnection` (Boot 3.1+).

### Q5. `@Mock` vs `@MockBean` / `@MockitoBean` vs `@Spy`?
`@Mock` (Mockito) is a plain mock for unit tests. `@MockBean` **replaces a bean in the Spring context** with a mock (and creates a new context cache key, which slows suites down). `@Spy` / `@SpyBean` wraps a real object and lets you stub some methods.

### Q6. How do you test security?
`spring-security-test`: `@WithMockUser(username = "a", roles = "ADMIN")`, `@WithUserDetails("admin")`, the MockMvc post-processors `.with(httpBasic(..))`, `.with(user("x").roles("ADMIN"))`, `.with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))`, `.with(csrf())`. This project tests real logins and real JWTs end to end.

### Q7. What is the test context cache?
Spring caches application contexts by configuration key. Tests with the **same** annotations and config share one context, which keeps them fast. Different `@MockBean`s, properties or profiles create new contexts. All `@SpringBootTest` classes here use identical annotations on purpose, so they share one context and one in-memory DB.

### Q8. `@TestConfiguration`, `@ActiveProfiles`, `@TestPropertySource`, `@DynamicPropertySource`?
Add test-only beans; activate a profile (`test`); override properties; and register properties computed at runtime (e.g. a Testcontainers JDBC URL).

### Q9. `@Transactional` on tests: pros and cons?
Pro: every test rolls back automatically. Con: it can hide bugs (lazy loading works because the test's transaction is still open; no real commit or flush happens). Don't use it when testing transaction behaviour (see `TransactionDemoServiceTest`).

### Q10. How do you test `@Async` / scheduled code?
Make async methods return `CompletableFuture` and `join()` them in the test. Use Awaitility (`await().atMost(...)`) for eventually-consistent conditions. Test the scheduled method's logic directly, and its schedule separately.

### Q11. MockMvc vs TestRestTemplate vs WebTestClient vs RestAssured?
MockMvc runs no server (DispatcherServlet in memory) and is fast. `TestRestTemplate` / `WebTestClient` make real HTTP calls to `RANDOM_PORT`. RestAssured offers a BDD-style HTTP DSL.

### Q12. Contract testing?
Spring Cloud Contract or Pact verify that provider and consumer agree on the API, without full end-to-end environments.
