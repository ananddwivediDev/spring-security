# 07 · Aspect-Oriented Programming (AOP)

**Code:** [`LoggingAspect`](../src/main/java/com/interview/spring/aop/LoggingAspect.java), [`@LogExecutionTime`](../src/main/java/com/interview/spring/aop/LogExecutionTime.java) · **Try it:** call a few employee endpoints, then `GET /api/demo/aop/stats`

---

### Q1. What is AOP and why use it?
It separates **cross-cutting concerns** (logging, security, transactions, caching, metrics, retries, auditing) from business code. Instead of repeating timing code in 50 methods, you write it once in an aspect.

### Q2. Terminology?
* **Aspect**: the class holding cross-cutting logic (`LoggingAspect`)
* **Advice**: the action taken (`@Before`, `@AfterReturning`, `@AfterThrowing`, `@After`, `@Around`)
* **Join point**: a point in execution; in Spring AOP always a **method execution** on a bean
* **Pointcut**: an expression selecting join points (`execution(...)`, `within(...)`, `@annotation(...)`, `bean(...)`, `args(...)`)
* **Target**: the original object. **Proxy**: the wrapper Spring creates.
* **Weaving**: linking aspects to targets. Spring does it at runtime with proxies; AspectJ can do it at compile or load time.

### Q3. Advice types and when to use each?
| Advice | Runs | Example |
|---|---|---|
| `@Before` | before the method | counting calls (used here), access checks |
| `@AfterReturning` | after success, can read the result | auditing the result |
| `@AfterThrowing` | after an exception | error metrics (used here) |
| `@After` | always (like finally) | cleanup |
| `@Around` | wraps the call, decides whether to call `proceed()` | timing (used here), retries, caching, transactions |

### Q4. How does Spring AOP create proxies? JDK vs CGLIB?
* **JDK dynamic proxy**: implements the bean's *interfaces*. You can only inject by interface type.
* **CGLIB**: generates a *subclass*. It works without interfaces but can't advise `final` classes or methods.
Spring Boot defaults to CGLIB (`spring.aop.proxy-target-class=true`).

### Q5. Spring AOP vs AspectJ?
| Spring AOP | AspectJ |
|---|---|
| runtime proxies, Spring beans only | compile/load-time weaving, any object |
| method execution join points only | fields, constructors, static methods... |
| **self-invocation is not intercepted** | self-invocation is intercepted |
| simple, no special compiler | more powerful, more complex |
Spring AOP uses AspectJ's *annotations and pointcut language*, but not its weaving.

### Q6. Why doesn't an aspect, `@Transactional` or `@Cacheable` work when I call the method from the same class?
`this.method()` is a direct call on the target object and never goes through the proxy. It's the same root cause for `@Transactional`, `@Async`, `@Cacheable` and `@PreAuthorize`. See the `selfInvocation` transaction demo.

### Q7. Pointcut examples?
```java
execution(public * com.app.service.*.*(..))       // any public method in the service package
within(com.interview.spring..service..*)          // any type in any 'service' package (used here)
@annotation(com.interview.spring.aop.LogExecutionTime)   // annotated methods (used here)
@within(org.springframework.stereotype.Service)   // all methods of @Service classes
bean(*Service)                                    // by bean name
args(java.lang.Long, ..)                          // by argument types
```
Combine them with `&&`, `||` and `!`, and reuse them via `@Pointcut` methods.

### Q8. How do you order multiple aspects?
`@Order(1)` on the aspect class (lower runs first on the way in, last on the way out), or implement `Ordered`.

### Q9. Real-world aspects you have written?
Execution-time logging (like `@LogExecutionTime`), audit logging, rate limiting, retry (Spring Retry `@Retryable`), multi-tenant context, masking sensitive data in logs, and custom metrics.
