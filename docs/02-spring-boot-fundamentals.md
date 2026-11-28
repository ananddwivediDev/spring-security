# 02 · Spring Boot Fundamentals: Auto-configuration, Starters, Properties, Profiles

**Code:** [`SpringInterviewApplication`](../src/main/java/com/interview/spring/SpringInterviewApplication.java), [`application.yml`](../src/main/resources/application.yml), [`FeatureToggleService`](../src/main/java/com/interview/spring/core/FeatureToggleService.java) · **Try it:** `GET /api/core/config`, `GET /actuator/conditions` (as admin)

---

### Q1. What is Spring Boot and how is it different from Spring Framework?
Spring Framework provides DI, MVC, data access and so on, but you wire up the infrastructure yourself (DispatcherServlet, DataSource, transaction manager...). Spring Boot is an **opinionated layer on top** of it that adds:
* **Auto-configuration**: beans are configured based on the classpath and properties
* **Starters**: curated dependency sets with compatible versions
* **Embedded server**: Tomcat/Jetty/Undertow, run as `java -jar`
* **Externalised configuration**: properties/YAML/env vars/profiles
* **Production features**: Actuator (health, metrics), and no XML

### Q2. What does `@SpringBootApplication` do?
It combines three annotations:
* `@SpringBootConfiguration`: a specialised `@Configuration`
* `@EnableAutoConfiguration`: imports auto-configuration classes
* `@ComponentScan`: scans **this package and its sub-packages**. Put the main class in the root package, or beans in sibling packages won't be found.

### Q3. How does auto-configuration work internally?
1. `@EnableAutoConfiguration` → `AutoConfigurationImportSelector`
2. reads `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` (Boot 3; older versions used `spring.factories`) from every jar
3. each auto-config class is guarded by **conditions**: `@ConditionalOnClass(DataSource.class)`, `@ConditionalOnMissingBean`, `@ConditionalOnProperty`, `@ConditionalOnWebApplication`...
4. **Your beans win**: most auto-configured beans use `@ConditionalOnMissingBean`, so defining your own `PasswordEncoder`, `JwtDecoder` or `UserDetailsService` (as this project does) makes Boot back off.

How to see the decisions: start with `--debug`, or open `/actuator/conditions` (login as admin), which lists positive and negative matches.

### Q4. How do you exclude an auto-configuration?
`@SpringBootApplication(exclude = DataSourceAutoConfiguration.class)` or `spring.autoconfigure.exclude=...` in properties.

### Q5. How do you write your own auto-configuration / starter?
Create a `@AutoConfiguration` class with conditional beans, list it in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`, package it as `xyz-spring-boot-autoconfigure`, and add a `xyz-spring-boot-starter` that only pulls in dependencies. [`FeatureToggleService`](../src/main/java/com/interview/spring/core/FeatureToggleService.java) shows the condition mechanism on a single bean.

### Q6. What is a starter? Name some.
A dependency descriptor that brings in everything for a feature: `spring-boot-starter-web` (Spring MVC, Tomcat, Jackson), `-data-jpa` (Hibernate, Spring Data, HikariCP), `-security`, `-oauth2-resource-server`, `-validation`, `-actuator`, `-aop`, `-cache`, `-test` (JUnit 5, Mockito, AssertJ, MockMvc). See [`pom.xml`](../pom.xml).

### Q7. What does `spring-boot-starter-parent` give you?
Dependency **version management** (the BOM, so you omit versions), Java version, plugin configuration (including the `-parameters` compiler flag), resource filtering and sensible defaults. Without the parent, import `spring-boot-dependencies` as a BOM.

### Q8. Property source precedence (highest wins)?
1. Command-line args `--server.port=9090`
2. `SPRING_APPLICATION_JSON`
3. Java system properties `-Dserver.port=9090`
4. OS environment variables `SERVER_PORT=9090`
5. `application-{profile}.yml` outside the jar, then inside the jar
6. `application.yml` outside the jar, then inside the jar
7. `@PropertySource`, then defaults

That's why you can override any value in production without rebuilding.

### Q9. `application.properties` vs `application.yml`?
Same capability. YAML is hierarchical and supports multiple documents (`---`) in one file. If both exist, `.properties` takes precedence.

### Q10. How do you run Spring Boot on a different port, or with a random port?
`server.port=9090`; `server.port=0` gives a random port (used by `@SpringBootTest(webEnvironment = RANDOM_PORT)`).

### Q11. How does `java -jar` work for a Boot app?
`spring-boot-maven-plugin` builds a "fat jar": your classes in `BOOT-INF/classes`, dependencies in `BOOT-INF/lib`, and `Main-Class: org.springframework.boot.loader.launch.JarLauncher`, which creates a class loader for nested jars and calls your `Start-Class`.

### Q12. What happens at startup (`SpringApplication.run`)?
It creates the `SpringApplication`, decides the app type (servlet/reactive/none), loads `ApplicationContextInitializer`s and listeners, prepares the `Environment` (properties and profiles), prints the banner, creates the ApplicationContext, **refreshes** it (bean definitions, then auto-configuration conditions, then singletons, then the embedded Tomcat starts), calls `CommandLineRunner`/`ApplicationRunner` beans (see `DataSeeder`), and finally publishes `ApplicationReadyEvent`.

### Q13. `CommandLineRunner` vs `ApplicationRunner`?
Both run once after startup. `CommandLineRunner.run(String... args)` gets the raw args; `ApplicationRunner.run(ApplicationArguments)` gets parsed options. Order them with `@Order`.

### Q14. What is DevTools?
Automatic restart on classpath changes (two class loaders, so it's fast), LiveReload, and dev-friendly defaults (template caching off). It is excluded from the fat jar automatically.

### Q15. Spring Boot 2 vs 3?
Boot 3 requires **Java 17+** and **Jakarta EE 9+** (`javax.*` → `jakarta.*`). It also brings Spring Framework 6, Spring Security 6 (lambda DSL only, `WebSecurityConfigurerAdapter` removed), native images with GraalVM, Micrometer Observation, `ProblemDetail` support, and `RestClient` (3.2). Boot 3.2+ also supports virtual threads (`spring.threads.virtual.enabled=true`, needs Java 21).

### Q16. How would you make startup faster?
Lazy initialisation, excluding unused auto-configuration, Class Data Sharing / AOT / GraalVM native image, avoiding classpath scanning of huge packages, and checking `/actuator/startup` (with `BufferingApplicationStartup`).
